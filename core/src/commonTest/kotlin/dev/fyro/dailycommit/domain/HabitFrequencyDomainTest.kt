package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HabitFrequencyDomainTest {
    private val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
    private val swim = Habit(name = "Swim", frequency = HabitFrequency.None)

    // Wednesday, week of December 21 to 27
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun weeklyStreakCountsWeeksWithExactlyTheGoal() {
        val completions = gym.doneOn("2026-12-08", "2026-12-10", "2026-12-13", "2026-12-14", "2026-12-16", "2026-12-18")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(completions, today))
    }

    @Test
    fun extraDaysDoNotCarryOverToAnotherWeek() {
        val completions =
            gym.doneOn(
                "2026-12-07",
                "2026-12-08",
                "2026-12-09",
                "2026-12-10",
                "2026-12-11",
                "2026-12-12",
                "2026-12-14",
            )

        assertEquals(weeks(current = 0, longest = 1), gym.calculateStreak(completions, today))
    }

    @Test
    fun unfinishedCurrentWeekKeepsThePreviousStreak() {
        val completions = gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(completions, today))
    }

    @Test
    fun currentWeekCountsAsSoonAsItsGoalIsMet() {
        val completions =
            gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21", "2026-12-22", "2026-12-23")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(completions, today))
    }

    @Test
    fun missedWeekEndsTheStreakAfterSundayPasses() {
        val completions = gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21", "2026-12-22")

        val sunday = LocalDate(2026, 12, 27)
        val nextMonday = LocalDate(2026, 12, 28)

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(completions, sunday))
        assertEquals(weeks(current = 0, longest = 1), gym.calculateStreak(completions, nextMonday))
    }

    @Test
    fun weekCrossingAMonthIsOneWeek() {
        // Monday, November 30 to Sunday, December 6
        val completions = gym.doneOn("2026-11-30", "2026-12-01", "2026-12-06")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(completions, LocalDate(2026, 12, 6)))
    }

    @Test
    fun weekCrossingAYearIsOneWeekAndContinuesTheStreak() {
        // Monday, December 28 to Sunday, January 3, then the week of January 4
        val completions =
            gym.doneOn("2026-12-28", "2026-12-31", "2027-01-03", "2027-01-04", "2027-01-05", "2027-01-06")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(completions, LocalDate(2027, 1, 6)))
    }

    @Test
    fun onlyDaysMeetingTheDailyTargetCountTowardTheWeek() {
        val run =
            Habit(
                name = "Run",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.of(5),
                unit = "km",
                frequency = HabitFrequency.Weekly(2),
            )
        val full = listOf(run.logged("2026-12-14", 5), run.logged("2026-12-16", 2), run.logged("2026-12-16", 3))
        val short = listOf(run.logged("2026-12-14", 5), run.logged("2026-12-16", 4))

        assertEquals(weeks(current = 1, longest = 1), run.calculateStreak(full, today))
        assertEquals(weeks(current = 0, longest = 0), run.calculateStreak(short, today))
    }

    @Test
    fun changingFrequencyRecalculatesTheWholeHistory() {
        val completions = gym.doneOn("2026-12-14", "2026-12-15", "2026-12-16", "2026-12-23")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(completions, today))
        assertEquals(
            HabitStreak(current = 1, longest = 3, unit = StreakUnit.DAYS),
            gym.edit(frequency = HabitFrequency.Daily).calculateStreak(completions, today),
        )
    }

    @Test
    fun habitWithoutGoalHasNoStreak() {
        assertNull(swim.calculateStreak(swim.doneOn("2026-12-22", "2026-12-23"), today))
        assertEquals(emptySet(), swim.completedWeeks(swim.doneOn("2026-12-22", "2026-12-23")))
    }

    @Test
    fun completedDaysInMonthCountsEachDoneDayOfThatMonthOnce() {
        val completions =
            swim.doneOn("2025-12-05", "2026-11-30", "2026-12-01", "2026-12-23", "2026-12-23", "2027-01-01")

        assertEquals(2, swim.completedDaysInMonth(2026, Month.DECEMBER, completions))
        assertEquals(1, swim.completedDaysInMonth(2026, Month.NOVEMBER, completions))
        assertEquals(0, swim.completedDaysInMonth(2026, Month.OCTOBER, completions))
    }

    @Test
    fun completedDaysInWeekCountsMondayToSunday() {
        val completions = gym.doneOn("2026-12-20", "2026-12-21", "2026-12-21", "2026-12-27", "2026-12-28")

        assertEquals(2, gym.completedDaysInWeek(today, completions))
        assertEquals(1, gym.completedDaysInWeek(LocalDate(2026, 12, 14), completions))
    }

    @Test
    fun dailySummaryCountsOnlyDailyHabits() {
        val read = Habit(name = "Read")
        val completions = read.doneOn("2026-12-23") + gym.doneOn("2026-12-23")

        val summary = listOf(read, gym, swim).dailySummary(completions, today)

        assertEquals(1, summary.totalCount)
        assertEquals(setOf(read.id), summary.completedHabitIds)
        assertEquals(0, listOf(gym, swim).dailySummary(completions, today).totalCount)
    }

    @Test
    fun daysWithoutEntriesAreRestDaysUnlessTheHabitIsDaily() {
        val yesterday = LocalDate(2026, 12, 22)
        val tomorrow = LocalDate(2026, 12, 24)

        for (habit in listOf(gym, swim)) {
            assertEquals(DayStatus.REST, habit.dayState(yesterday, emptyList(), today).status)
            assertEquals(DayStatus.REST, habit.dayState(today, emptyList(), today).status)
            assertEquals(DayStatus.FUTURE, habit.dayState(tomorrow, emptyList(), today).status)
            assertEquals(
                DayStatus.COMPLETE,
                habit.dayState(yesterday, habit.doneOn("2026-12-22"), today).status,
            )
        }
        assertEquals(DayStatus.MISSED, Habit(name = "Read").dayState(yesterday, emptyList(), today).status)
    }

    private fun weeks(
        current: Int,
        longest: Int,
    ) = HabitStreak(current = current, longest = longest, unit = StreakUnit.WEEKS)

    private fun Habit.doneOn(vararg dates: String): List<HabitCompletion> =
        dates.map { HabitCompletion(habitId = id, date = LocalDate.parse(it)) }

    private fun Habit.logged(
        date: String,
        value: Int,
    ) = HabitCompletion(habitId = id, value = Fixed.of(value), date = LocalDate.parse(date))
}
