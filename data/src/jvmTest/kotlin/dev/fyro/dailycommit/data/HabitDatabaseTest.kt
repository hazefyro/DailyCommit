package dev.fyro.dailycommit.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dev.fyro.dailycommit.model.Habit
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class HabitDatabaseTest {
    private val directory = Files.createTempDirectory("dailycommit-test")

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    @Test
    fun opensANewAndAnExistingFile() =
        runBlocking {
            val habit = Habit(name = "Water", createdAt = Instant.parse("2026-12-21T08:00:00Z"))
            val first = HabitDatabase(directory)
            assertTrue(first.canOpen())
            first.repository.saveHabit(habit)

            val second = HabitDatabase(directory)
            assertTrue(second.canOpen())
            assertEquals(listOf(habit), second.repository.getHabits())
        }

    @Test
    fun keepsAFileThatIsNotADatabase() =
        runBlocking {
            val database = HabitDatabase(directory)
            val content = "not a database ".repeat(1000)
            database.file.writeText(content)

            assertFalse(database.canOpen())
            assertEquals(content, database.file.readText())
        }

    @Test
    fun doesNotOpenAFileFromANewerVersion() =
        runBlocking {
            assertTrue(HabitDatabase(directory).canOpen())
            val database = HabitDatabase(directory)
            BundledSQLiteDriver().open(database.file.toString()).use { it.execSQL("PRAGMA user_version = 999") }

            assertFalse(database.canOpen())
        }
}
