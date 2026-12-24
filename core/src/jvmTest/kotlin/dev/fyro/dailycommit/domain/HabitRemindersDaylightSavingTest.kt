package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Runs only on the JVM, because browsers know no time zones by name without an extra library. */
class HabitRemindersDaylightSavingTest {
    private val warsaw = TimeZone.of("Europe/Warsaw")

    private fun nextReminder(
        time: LocalTime,
        now: String,
    ): Instant? =
        Habit(name = "Meditate", reminderTime = time).let { habit ->
            listOf(habit).nextReminders(Instant.parse(now), warsaw)[habit.id]
        }

    @Test
    fun keepsTheLocalTimeWhenClocksChange() {
        val evening = LocalTime(20, 0)

        assertEquals(Instant.parse("2026-03-28T19:00:00Z"), nextReminder(evening, now = "2026-03-28T12:00:00Z"))
        assertEquals(Instant.parse("2026-03-29T18:00:00Z"), nextReminder(evening, now = "2026-03-28T19:00:00Z"))
    }

    @Test
    fun movesATimeThatDoesNotExistForward() {
        // Clocks go from 02:00 to 03:00, so 02:30 becomes 03:30.
        assertEquals(
            Instant.parse("2026-03-29T01:30:00Z"),
            nextReminder(LocalTime(2, 30), now = "2026-03-28T12:00:00Z"),
        )
    }

    @Test
    fun usesARepeatedTimeOnlyOnce() {
        // 02:30 comes twice, at 00:30 and 01:30 UTC.
        assertEquals(
            Instant.parse("2026-10-25T00:30:00Z"),
            nextReminder(LocalTime(2, 30), now = "2026-10-24T12:00:00Z"),
        )
        assertEquals(
            Instant.parse("2026-10-26T01:30:00Z"),
            nextReminder(LocalTime(2, 30), now = "2026-10-25T00:30:00Z"),
        )
    }
}
