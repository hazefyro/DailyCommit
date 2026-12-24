package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HabitRemindersTest {
    // Browsers know no time zones by name without an extra library.
    private val timeZone = UtcOffset(hours = 1).asTimeZone()

    // Wednesday
    private val today = LocalDate(2026, 12, 23)
    private val reminderToday = Instant.parse("2026-12-23T19:00:00Z")
    private val reminderTomorrow = Instant.parse("2026-12-24T19:00:00Z")
    private val meditate = Habit(name = "Meditate", reminderTime = LocalTime(20, 0))
    private val water =
        Habit(
            name = "Water",
            type = HabitType.COUNT,
            targetValue = Fixed.of(8),
            reminderTime = LocalTime(20, 0),
        )

    private fun Habit.next(now: Instant): Instant? = listOf(this).nextReminders(now, timeZone)[id]

    private fun Habit.isDue(
        now: Instant,
        plannedAt: Instant? = reminderToday,
        completions: List<HabitCompletion> = emptyList(),
        timeZone: TimeZone = this@HabitRemindersTest.timeZone,
    ): Boolean {
        val planned = if (plannedAt == null) emptyMap() else mapOf(id to plannedAt)
        return listOf(this).dueReminders(planned, completions.dailyTotalsByHabit(), now, timeZone) == listOf(this)
    }

    private fun Habit.entry(
        day: Int,
        value: Int = 1,
    ) = HabitCompletion(habitId = id, value = Fixed.of(value.toLong()), date = LocalDate(2026, 12, day))

    @Test
    fun nextReminderIsLaterTodayOrTomorrow() {
        assertEquals(reminderToday, meditate.next(reminderToday - 1.minutes))
        assertEquals(reminderTomorrow, meditate.next(reminderToday))
        assertEquals(reminderTomorrow, meditate.next(reminderToday + 1.hours))
    }

    @Test
    fun onlyActiveHabitsWithATimeHaveANextReminder() {
        val habits =
            listOf(
                meditate,
                Habit(name = "Without reminder"),
                Habit(name = "Archived", reminderTime = LocalTime(8, 0)).archive(),
                Habit(name = "Deleted", reminderTime = LocalTime(8, 0)).delete(),
            )

        assertEquals(mapOf(meditate.id to reminderToday), habits.nextReminders(reminderToday - 1.hours, timeZone))
    }

    @Test
    fun remindsOnceTheTimeHasPassed() {
        assertFalse(meditate.isDue(reminderToday - 1.minutes))
        assertTrue(meditate.isDue(reminderToday))
        assertTrue(meditate.isDue(reminderToday + 10.minutes))
    }

    @Test
    fun remindsLateOnTheSameDayOnly() {
        assertTrue(meditate.isDue(reminderToday + 3.hours))
        // Midnight
        assertFalse(meditate.isDue(reminderToday + 4.hours))
        assertFalse(meditate.isDue(reminderTomorrow + 1.minutes))
    }

    @Test
    fun ignoresATimeThatHadPassedBeforeItWasPlanned() {
        assertFalse(meditate.isDue(reminderToday + 1.minutes, plannedAt = null))
        assertFalse(meditate.isDue(reminderToday + 1.minutes, plannedAt = reminderTomorrow))
    }

    @Test
    fun ignoresAPlanForAnotherTimeOrTimeZone() {
        val now = reminderToday + 5.minutes

        assertFalse(meditate.copy(reminderTime = LocalTime(21, 0)).isDue(now))
        assertFalse(meditate.copy(reminderTime = null).isDue(now))
        assertFalse(meditate.isDue(now, timeZone = UtcOffset(hours = -5).asTimeZone()))
    }

    @Test
    fun archivedAndDeletedHabitsStayQuiet() {
        assertFalse(meditate.archive().isDue(reminderToday))
        assertFalse(meditate.delete().isDue(reminderToday))
    }

    @Test
    fun dailyHabitStaysQuietOnceItsGoalIsMet() {
        assertTrue(water.isDue(reminderToday, completions = listOf(water.entry(day = 23, value = 7))))
        assertTrue(water.isDue(reminderToday, completions = listOf(water.entry(day = 22, value = 8))))
        assertFalse(
            water.isDue(
                reminderToday,
                completions = listOf(water.entry(day = 23, value = 7), water.entry(day = 23)),
            ),
        )
        assertFalse(meditate.isDue(reminderToday, completions = listOf(meditate.entry(day = 23))))
    }

    @Test
    fun weeklyHabitStaysQuietOnceTheDayOrTheWeekIsDone() {
        val gym = meditate.copy(frequency = HabitFrequency.Weekly(2))

        assertTrue(gym.needsReminder(gym.dailyTotals(listOf(gym.entry(day = 21))), today))
        assertFalse(gym.needsReminder(gym.dailyTotals(listOf(gym.entry(day = 23))), today))
        assertFalse(gym.needsReminder(gym.dailyTotals(listOf(gym.entry(day = 21), gym.entry(day = 22))), today))
        // The week before
        assertTrue(gym.needsReminder(gym.dailyTotals(listOf(gym.entry(day = 19), gym.entry(day = 20))), today))
    }

    @Test
    fun habitWithoutGoalStaysQuietAfterAnyEntry() {
        val withoutGoal = water.copy(frequency = HabitFrequency.None)
        val entry = withoutGoal.entry(day = 23)

        assertTrue(withoutGoal.needsReminder(withoutGoal.dailyTotals(listOf(withoutGoal.entry(day = 22))), today))
        assertFalse(withoutGoal.needsReminder(withoutGoal.dailyTotals(listOf(entry)), today))
        assertTrue(
            withoutGoal.needsReminder(withoutGoal.dailyTotals(listOf(entry.copy(deletedAt = reminderToday))), today),
        )
    }
}
