package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

class BackupFormatTest {
    private val created = Instant.parse("2026-12-20T08:00:00.123456789Z")
    private val updated = Instant.parse("2026-12-21T09:30:00Z")
    private val exportedAt = Instant.parse("2026-12-24T10:00:00Z")
    private val habit =
        Habit(
            id = Uuid.parse("0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f"),
            name = "Run",
            type = HabitType.MEASURABLE,
            targetValue = Fixed.parse("5.25"),
            unit = "km",
            frequency = HabitFrequency.Weekly(3),
            icon = HabitIcon.FOOTPRINTS,
            color = HabitColor.TANGERINE,
            sortOrder = 2,
            createdAt = created,
            updatedAt = updated,
            archivedAt = updated,
        )
    private val entry =
        HabitCompletion(
            id = Uuid.parse("0193d0e5-1111-7222-8333-444455556666"),
            habitId = habit.id,
            value = Fixed.parse("3.5"),
            date = LocalDate(2026, 12, 20),
            note = "Zażółć \"gęślą\" 🏃",
            createdAt = created,
            updatedAt = updated,
            deletedAt = updated,
        )
    private val data = HabitData(listOf(habit), listOf(entry))

    /** A file from version 1, which had no reminders. */
    private val versionOne =
        """{"formatVersion":1,"exportedAt":"2026-12-24T10:00:00Z",""" +
            """"habits":[{"id":"0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f","name":"Run","type":"MEASURABLE",""" +
            """"targetRaw":525,"unit":"km","frequency":{"type":"weekly","times":3},"description":null,""" +
            """"icon":"FOOTPRINTS","color":"TANGERINE","sortOrder":2,"createdAt":"2026-12-20T08:00:00.123456789Z",""" +
            """"updatedAt":"2026-12-21T09:30:00Z","archivedAt":"2026-12-21T09:30:00Z","deletedAt":null}],""" +
            """"completions":[{"id":"0193d0e5-1111-7222-8333-444455556666",""" +
            """"habitId":"0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f","valueRaw":350,"date":"2026-12-20",""" +
            """"note":"Zażółć \"gęślą\" 🏃","createdAt":"2026-12-20T08:00:00.123456789Z",""" +
            """"updatedAt":"2026-12-21T09:30:00Z","deletedAt":"2026-12-21T09:30:00Z"}]}"""

    private val dataWithReminder = data.copy(habits = listOf(habit.copy(reminderTime = LocalTime(7, 30))))

    /** A file from version 2. If this text has to change, raise the format version and keep reading this one. */
    private val versionTwo =
        versionOne
            .replace(""""formatVersion":1""", """"formatVersion":2""")
            .replace(""""color":"TANGERINE",""", """"color":"TANGERINE","reminderTime":"07:30",""")

    @Test
    fun readsVersionOne() {
        assertEquals(BackupContent.Valid(data), readBackup(versionOne))
    }

    @Test
    fun writesAndReadsVersionTwo() {
        assertEquals(versionTwo, dataWithReminder.toBackupText(exportedAt))
        assertEquals(BackupContent.Valid(dataWithReminder), readBackup(versionTwo))
        assertEquals(BackupContent.Valid(data), readBackup(data.toBackupText(exportedAt)))
    }

    @Test
    fun readsAnExportWithoutData() {
        assertEquals(BackupContent.Valid(HabitData()), readBackup(HabitData().toBackupText(exportedAt)))
    }

    @Test
    fun recognizesANewerFormatWithUnknownContent() {
        assertEquals(BackupContent.NewerFormat, readBackup("""{"formatVersion":3,"habits":"moved"}"""))
        assertEquals(
            BackupContent.NewerFormat,
            readBackup(versionTwo.replace(""""formatVersion":2""", """"formatVersion":3""")),
        )
    }

    @Test
    fun rejectsDamagedFiles() {
        val damaged =
            mapOf(
                "empty" to "",
                "not JSON" to "Hello",
                "other JSON" to """{"name":"package"}""",
                "cut off" to versionOne.dropLast(40),
                "text after the end" to "$versionOne}",
                "without entries" to versionOne.substringBefore(",\"completions\"") + "}",
                "habit without ID" to versionOne.replace(""""id":"${habit.id}",""", ""),
                "habit without update time" to versionOne.replaceFirst(""""updatedAt":"2026-12-21T09:30:00Z",""", ""),
                "blank name" to versionOne.replace("\"Run\"", "\" \""),
                "unknown icon" to versionOne.replace("FOOTPRINTS", "ROCKET"),
                "invalid reminder" to versionTwo.replace("07:30", "24:30"),
                "invalid date" to versionOne.replace("\"2026-12-20\"", "\"2026-02-30\""),
                "zero entry" to versionOne.replace("\"valueRaw\":350", "\"valueRaw\":0"),
                "repeated habit" to HabitData(listOf(habit, habit)).toBackupText(exportedAt),
                "repeated entry" to HabitData(completions = listOf(entry, entry)).toBackupText(exportedAt),
                "date outside the calendar" to versionOne.replace("\"2026-12-20\"", "\"-999999999-01-01\""),
            )

        for ((name, text) in damaged) {
            assertEquals(BackupContent.Damaged, readBackup(text), name)
        }
    }
}
