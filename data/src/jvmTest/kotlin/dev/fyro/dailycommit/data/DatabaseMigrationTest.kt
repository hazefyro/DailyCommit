package dev.fyro.dailycommit.data

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dev.fyro.dailycommit.backup.BackupContent
import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.readBackup
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.fileSize
import kotlin.io.path.readText
import kotlin.io.path.writeBytes
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val SCHEMA_DIRECTORY = "schemas/dev.fyro.dailycommit.data.DailyCommitDatabase"

class DatabaseMigrationTest {
    private val directory = Files.createTempDirectory("dailycommit-migration-test")
    private val file = directory.resolve(DATABASE_NAME).toString()

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    private val createdAt = Instant.fromEpochSeconds(1_780_000_000)
    private val habit =
        Habit(
            id = Uuid.parse("0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f"),
            name = "Run",
            type = HabitType.MEASURABLE,
            targetValue = Fixed.parse("5.25"),
            unit = "km",
            frequency = HabitFrequency.Weekly(3),
            description = "Before work",
            icon = HabitIcon.FOOTPRINTS,
            color = HabitColor.TANGERINE,
            sortOrder = 2,
            createdAt = createdAt,
        )
    private val entry =
        HabitCompletion(
            id = Uuid.parse("0193d0e5-1111-7222-8333-444455556666"),
            habitId = habit.id,
            value = Fixed.parse("3.5"),
            date = LocalDate(2026, 12, 20),
            note = "Rain",
            createdAt = createdAt,
            updatedAt = createdAt,
        )
    private val insertEntry =
        "INSERT INTO completions VALUES ('${entry.id}', '${habit.id}', 350, '2026-12-20', 'Rain', " +
            "1780000000000000000, 1780000000000000000, NULL)"

    @Test
    fun keepsHabitsAndEntriesFromVersionOne() {
        createDatabase(version = 1) {
            execSQL(
                "INSERT INTO habits VALUES ('${habit.id}', 'Run', 'MEASURABLE', 525, 'km', 'weekly', 3, " +
                    "'Before work', 'FOOTPRINTS', 'TANGERINE', 2, " +
                    "1780000000000000000, 1780000000000000000, NULL, NULL)",
            )
            execSQL(insertEntry)
        }

        withMigratedDatabase { repository ->
            assertStored(habit, repository)

            val withReminder = habit.edit(reminderTime = LocalTime(20, 0), at = createdAt)
            repository.saveHabit(withReminder)
            assertEquals(LocalTime(20, 0), repository.getHabit(habit.id)?.reminderTime)
        }
    }

    @Test
    fun keepsHabitsAndEntriesFromVersionTwo() {
        createDatabase(version = 2) {
            execSQL(
                "INSERT INTO habits VALUES ('${habit.id}', 'Run', 'MEASURABLE', 525, 'km', 'weekly', 3, " +
                    "'Before work', 'FOOTPRINTS', 'TANGERINE', '20:00', 2, " +
                    "1780000000000000000, 1780000000000000000, NULL, NULL)",
            )
            execSQL(insertEntry)
        }

        withMigratedDatabase { repository -> assertStored(habit.copy(reminderTime = LocalTime(20, 0)), repository) }
    }

    /** Each file was made by the released app, together with an export of everything in it. */
    @Test
    fun keepsEverythingFromReleasedVersions() {
        for (version in listOf("v0.1.0", "v0.1.1")) {
            Path.of(file).writeBytes(resource("$version.db"))
            val expected = assertIs<BackupContent.Valid>(readBackup(resource("$version.json").decodeToString())).data
            assertTrue(expected.habits.isNotEmpty() && expected.completions.isNotEmpty())

            withMigratedDatabase { repository ->
                assertEquals(expected, repository.exportData(), version)
                assertEquals(
                    InMemoryHabitRepository(expected.habits, expected.completions).getDailyTotals(),
                    repository.getDailyTotals(),
                )
            }
            // The migrated file opens again
            withMigratedDatabase { repository -> assertEquals(expected, repository.exportData(), version) }
        }
    }

    @Test
    fun givesEveryMigratedRecordItsOwnRevision() {
        Path.of(file).writeBytes(resource("v0.1.1.db"))

        withMigratedDatabase { repository ->
            val all = repository.getChanges(0)
            val count = all.data.habits.size + all.data.completions.size
            assertEquals(repository.exportData(), all.data)
            assertEquals(count.toLong(), all.lastRevision)
            for (revision in 0L..all.lastRevision) {
                val changes = repository.getChanges(revision).data
                assertEquals(count - revision.toInt(), changes.habits.size + changes.completions.size)
            }

            repository.saveHabit(habit)
            assertEquals(HabitData(habits = listOf(habit)), repository.getChanges(all.lastRevision).data)
        }
    }

    @Test
    fun halvesTheSizeOfALargeFile() {
        createDatabase(version = 3) {
            execSQL(
                "WITH RECURSIVE day(n) AS (SELECT 0 UNION ALL SELECT n + 1 FROM day WHERE n < 9999) " +
                    "INSERT INTO completions SELECT printf('0193d0e5-1111-7222-8333-%012x', n * 7919 % 10000), " +
                    "'${habit.id}', 100, date('2000-01-01', n || ' days'), NULL, n, n, NULL FROM day",
            )
        }
        val before = Path.of(file).fileSize()

        withMigratedDatabase { repository -> assertEquals(10_000, repository.exportData().completions.size) }

        val after = Path.of(file).fileSize()
        assertTrue(after < before * 0.6, "$before bytes became $after")
    }

    @Test
    fun leavesTheFileUnchangedWhenAValueCannotBeConverted() {
        createDatabase(version = 3) {
            execSQL(insertEntry)
            execSQL(insertEntry.replace("${entry.id}", "broken"))
        }

        assertFails { withMigratedDatabase { it.exportData() } }

        BundledSQLiteDriver().open(file).use { connection ->
            connection.prepare("SELECT COUNT(*) FROM completions WHERE date = '2026-12-20'").use { statement ->
                statement.step()
                assertEquals(2, statement.getLong(0))
            }
        }
    }

    private fun resource(name: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/released/$name")) { "Missing $name" }.use { it.readBytes() }

    private suspend fun assertStored(
        expected: Habit,
        repository: HabitRepository,
    ) {
        assertEquals(HabitData(listOf(expected), listOf(entry)), repository.exportData())
        assertEquals(listOf(expected), repository.observeHabits().first())
        assertEquals(mapOf(habit.id to mapOf(entry.date to entry.value)), repository.observeDailyTotals().first())
    }

    private fun withMigratedDatabase(block: suspend (HabitRepository) -> Unit) {
        val database = Room.databaseBuilder<DailyCommitDatabase>(name = file).buildDailyCommitDatabase()
        try {
            runBlocking { block(RoomHabitRepository(database)) }
        } finally {
            database.close()
        }
    }

    /** Creates the file as an older app left it, from the schema that Room saved for that [version]. */
    private fun createDatabase(
        version: Int,
        insertRows: SQLiteConnection.() -> Unit,
    ) {
        val schema = Json.parseToJsonElement(Path.of(SCHEMA_DIRECTORY, "$version.json").readText())
        val database = schema.jsonObject.getValue("database")
        val connection = BundledSQLiteDriver().open(file)
        try {
            for (entity in database.list("entities")) {
                val tableName = entity.text("tableName")
                for (item in listOf(entity) + entity.list("indices")) {
                    connection.execSQL(item.text("createSql").replace("\${TABLE_NAME}", tableName))
                }
            }
            database.list("setupQueries").forEach { connection.execSQL(it.jsonPrimitive.content) }
            connection.execSQL("PRAGMA user_version = $version")
            connection.insertRows()
        } finally {
            connection.close()
        }
    }
}

private fun JsonElement.list(key: String): List<JsonElement> = jsonObject[key]?.jsonArray.orEmpty()

private fun JsonElement.text(key: String): String = jsonObject.getValue(key).jsonPrimitive.content
