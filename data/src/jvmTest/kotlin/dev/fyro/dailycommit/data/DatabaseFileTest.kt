package dev.fyro.dailycommit.data

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class DatabaseFileTest {
    private val directory = Files.createTempDirectory("dailycommit-test")
    private val today = LocalDate(2026, 12, 21)
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00Z")

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    private fun <T> withDatabase(
        driver: SQLiteDriver = BundledSQLiteDriver(),
        block: suspend (HabitRepository, HabitDao) -> T,
    ): T {
        val database =
            Room
                .databaseBuilder<DailyCommitDatabase>(name = directory.resolve(DATABASE_NAME).toString())
                .buildDailyCommitDatabase(driver)
        return try {
            runBlocking { block(RoomHabitRepository(database), database.habitDao()) }
        } finally {
            database.close()
        }
    }

    @Test
    fun keepsDataAfterReopening() {
        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), createdAt = t1)
        val deleted = Habit(name = "Old", createdAt = t1)
        val kept =
            withDatabase { repository, _ ->
                repository.saveHabit(water)
                repository.saveHabit(deleted)
                repository.deleteHabit(deleted.id, at = t2)
                val first = repository.recordCompletion(water.id, today, value = Fixed.parse("1.25"), at = t1)
                repository.recordCompletion(water.id, today, at = t2)
                repository.undoLatestCompletion(water.id, today, at = t2)
                first
            }

        withDatabase { repository, dao ->
            assertEquals(listOf(water), repository.observeHabits().first())
            assertEquals(listOf(kept), repository.observeCompletions().first())

            // Soft-deleted rows stay in the file for sync
            assertNull(repository.getHabit(deleted.id))
            assertEquals(deleted.delete(t2), assertNotNull(dao.findHabit(deleted.id.toString())).toHabit())
            assertEquals(
                listOf(null, t2),
                dao.findCompletions(water.id.toString(), today.toString()).map { it.toCompletion().deletedAt },
            )
        }
    }

    @Test
    fun keepsReorderedHabitsAfterReopening() {
        val first = Habit(name = "First", sortOrder = 0, createdAt = t1)
        val second = Habit(name = "Second", sortOrder = 1, createdAt = t1)
        val third = Habit(name = "Third", sortOrder = 2, createdAt = t1)

        withDatabase { repository, _ ->
            repository.saveHabit(first)
            repository.saveHabit(second)
            repository.saveHabit(third)
            repository.reorderHabits(listOf(third.id, first.id, second.id), at = t2)
        }

        withDatabase { repository, _ ->
            val active = repository.observeHabits().first().activeHabits()
            assertEquals(listOf(third.id, first.id, second.id), active.map(Habit::id))
            assertEquals(listOf(0, 1, 2), active.map(Habit::sortOrder))
        }
    }

    @Test
    fun neverUsesTheCallingThread() {
        val driver = ThreadRecordingDriver()
        val habit = Habit(name = "Meditate", createdAt = t1)
        val other = Habit(name = "Read", sortOrder = 1, createdAt = t1)

        withDatabase(driver) { repository, _ ->
            repository.saveHabit(habit)
            repository.saveHabit(other)
            repository.reorderHabits(listOf(other.id, habit.id), at = t2)
            assertTrue(repository.toggleBooleanCompletion(habit.id, today, at = t1))
            repository.undoLatestCompletion(habit.id, today, at = t2)
            repository.archiveHabit(habit.id, at = t2)
            repository.getHabit(habit.id)
            repository.observeHabits().first()
            repository.observeCompletions().first()

            assertTrue(driver.threads.isNotEmpty())
            assertFalse(Thread.currentThread() in driver.threads)
        }
    }
}

/** Remembers every thread that opens the database or prepares, runs or reads a statement. */
private class ThreadRecordingDriver(
    private val delegate: SQLiteDriver = BundledSQLiteDriver(),
) : SQLiteDriver by delegate {
    val threads: MutableSet<Thread> = ConcurrentHashMap.newKeySet()

    override fun open(fileName: String): SQLiteConnection {
        threads += Thread.currentThread()
        return Connection(delegate.open(fileName))
    }

    private inner class Connection(
        private val delegate: SQLiteConnection,
    ) : SQLiteConnection by delegate {
        override fun prepare(sql: String): SQLiteStatement {
            threads += Thread.currentThread()
            return Statement(delegate.prepare(sql))
        }
    }

    private inner class Statement(
        private val delegate: SQLiteStatement,
    ) : SQLiteStatement by delegate {
        override fun step(): Boolean {
            threads += Thread.currentThread()
            return delegate.step()
        }
    }
}
