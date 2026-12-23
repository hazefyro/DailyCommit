package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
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

    /** A file from version 1. If this text has to change, raise the format version and keep reading this one. */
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

    @Test
    fun writesAndReadsVersionOne() {
        assertEquals(versionOne, data.toBackupText(exportedAt))
        assertEquals(BackupContent.Valid(data), readBackup(versionOne))
    }

    @Test
    fun readsAnExportWithoutData() {
        assertEquals(BackupContent.Valid(HabitData()), readBackup(HabitData().toBackupText(exportedAt)))
    }

    @Test
    fun recognizesANewerFormatWithUnknownContent() {
        assertEquals(BackupContent.NewerFormat, readBackup("""{"formatVersion":2,"habits":"moved"}"""))
        assertEquals(
            BackupContent.NewerFormat,
            readBackup(versionOne.replace(""""formatVersion":1""", """"formatVersion":2""")),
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
                "invalid date" to versionOne.replace("\"2026-12-20\"", "\"2026-02-30\""),
                "zero entry" to versionOne.replace("\"valueRaw\":350", "\"valueRaw\":0"),
                "repeated habit" to HabitData(listOf(habit, habit)).toBackupText(exportedAt),
                "repeated entry" to HabitData(completions = listOf(entry, entry)).toBackupText(exportedAt),
                "day total too large" to
                    HabitData(
                        completions =
                            List(2) {
                                HabitCompletion(habitId = habit.id, date = entry.date, value = Fixed(Long.MAX_VALUE))
                            },
                    ).toBackupText(exportedAt),
            )

        for ((name, text) in damaged) {
            assertEquals(BackupContent.Damaged, readBackup(text), name)
        }
    }
}
