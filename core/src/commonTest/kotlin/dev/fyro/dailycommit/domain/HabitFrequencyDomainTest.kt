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
import kotlin.test.assertFalse
import kotlin.test.assertNull

class HabitFrequencyDomainTest {
    private val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
    private val swim = Habit(name = "Swim", frequency = HabitFrequency.None)

    // Wednesday, week of December 21 to 27
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun weeklyStreakCountsWeeksWithExactlyTheGoal() {
        val totals = gym.doneOn("2026-12-08", "2026-12-10", "2026-12-13", "2026-12-14", "2026-12-16", "2026-12-18")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(totals, today))
    }

    @Test
    fun extraDaysDoNotCarryOverToAnotherWeek() {
        val totals =
            gym.doneOn(
                "2026-12-07",
                "2026-12-08",
                "2026-12-09",
                "2026-12-10",
                "2026-12-11",
                "2026-12-12",
                "2026-12-14",
            )

        assertEquals(weeks(current = 0, longest = 1), gym.calculateStreak(totals, today))
    }

    @Test
    fun unfinishedCurrentWeekKeepsThePreviousStreak() {
        val totals = gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(totals, today))
    }

    @Test
    fun currentWeekCountsAsSoonAsItsGoalIsMet() {
        val totals =
            gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21", "2026-12-22", "2026-12-23")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(totals, today))
    }

    @Test
    fun missedWeekEndsTheStreakAfterSundayPasses() {
        val totals = gym.doneOn("2026-12-14", "2026-12-16", "2026-12-18", "2026-12-21", "2026-12-22")

        val sunday = LocalDate(2026, 12, 27)
        val nextMonday = LocalDate(2026, 12, 28)

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(totals, sunday))
        assertEquals(weeks(current = 0, longest = 1), gym.calculateStreak(totals, nextMonday))
    }

    @Test
    fun weekCrossingAMonthIsOneWeek() {
        // Monday, November 30 to Sunday, December 6
        val totals = gym.doneOn("2026-11-30", "2026-12-01", "2026-12-06")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(totals, LocalDate(2026, 12, 6)))
    }

    @Test
    fun weekCrossingAYearIsOneWeekAndContinuesTheStreak() {
        // Monday, December 28 to Sunday, January 3, then the week of January 4
        val totals =
            gym.doneOn("2026-12-28", "2026-12-31", "2027-01-03", "2027-01-04", "2027-01-05", "2027-01-06")

        assertEquals(weeks(current = 2, longest = 2), gym.calculateStreak(totals, LocalDate(2027, 1, 6)))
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

        assertEquals(weeks(current = 1, longest = 1), run.calculateStreak(run.dailyTotals(full), today))
        assertEquals(weeks(current = 0, longest = 0), run.calculateStreak(run.dailyTotals(short), today))
    }

    @Test
    fun changingFrequencyRecalculatesTheWholeHistory() {
        val totals = gym.doneOn("2026-12-14", "2026-12-15", "2026-12-16", "2026-12-23")

        assertEquals(weeks(current = 1, longest = 1), gym.calculateStreak(totals, today))
        assertEquals(
            HabitStreak(current = 1, longest = 3, unit = StreakUnit.DAYS),
            gym.edit(frequency = HabitFrequency.Daily).calculateStreak(totals, today),
        )
    }

    @Test
    fun habitWithoutGoalHasNoStreak() {
        assertNull(swim.calculateStreak(swim.doneOn("2026-12-22", "2026-12-23"), today))
        assertFalse(swim.isWeeklyGoalMet(today, swim.doneOn("2026-12-22", "2026-12-23")))
    }

    @Test
    fun completedDaysInMonthCountsEachDoneDayOfThatMonthOnce() {
        val totals =
            swim.doneOn("2025-12-05", "2026-11-30", "2026-12-01", "2026-12-23", "2026-12-23", "2027-01-01")

        assertEquals(2, swim.completedDaysInMonth(2026, Month.DECEMBER, totals))
        assertEquals(1, swim.completedDaysInMonth(2026, Month.NOVEMBER, totals))
        assertEquals(0, swim.completedDaysInMonth(2026, Month.OCTOBER, totals))
    }

    @Test
    fun completedDaysInWeekCountsMondayToSunday() {
        val totals = gym.doneOn("2026-12-20", "2026-12-21", "2026-12-21", "2026-12-27", "2026-12-28")

        assertEquals(2, gym.completedDaysInWeek(today, totals))
        assertEquals(1, gym.completedDaysInWeek(LocalDate(2026, 12, 14), totals))
    }

    @Test
    fun dailySummaryCountsOnlyDailyHabits() {
        val read = Habit(name = "Read")
        val totals = mapOf(read.id to read.doneOn("2026-12-23"), gym.id to gym.doneOn("2026-12-23"))

        val summary = listOf(read, gym, swim).dailySummary(totals, today)

        assertEquals(1, summary.totalCount)
        assertEquals(setOf(read.id), summary.completedHabitIds)
        assertEquals(0, listOf(gym, swim).dailySummary(totals, today).totalCount)
    }

    @Test
    fun daysWithoutEntriesAreRestDaysUnlessTheHabitIsDaily() {
        val yesterday = LocalDate(2026, 12, 22)
        val tomorrow = LocalDate(2026, 12, 24)

        for (habit in listOf(gym, swim)) {
            assertEquals(DayStatus.REST, habit.dayState(yesterday, emptyMap(), today).status)
            assertEquals(DayStatus.REST, habit.dayState(today, emptyMap(), today).status)
            assertEquals(DayStatus.FUTURE, habit.dayState(tomorrow, emptyMap(), today).status)
            assertEquals(
                DayStatus.COMPLETE,
                habit.dayState(yesterday, habit.doneOn("2026-12-22"), today).status,
            )
        }
        assertEquals(DayStatus.MISSED, Habit(name = "Read").dayState(yesterday, emptyMap(), today).status)
    }

    private fun weeks(
        current: Int,
        longest: Int,
    ) = HabitStreak(current = current, longest = longest, unit = StreakUnit.WEEKS)

    private fun Habit.doneOn(vararg dates: String): DailyTotals =
        dailyTotals(dates.map { HabitCompletion(habitId = id, date = LocalDate.parse(it)) })

    private fun Habit.logged(
        date: String,
        value: Int,
    ) = HabitCompletion(habitId = id, value = Fixed.of(value), date = LocalDate.parse(date))
}
