package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class HabitStreakTest {
    private val today = LocalDate(2026, 12, 20)

    @Test
    fun emptyCompletionsGiveZeroStreak() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)

        val streak = habit.calculateStreak(emptyMap(), today)

        assertEquals(HabitStreak(current = 0, longest = 0), streak)
    }

    @Test
    fun countsCurrentStreakIncludingToday() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)
        val completions =
            listOf(0, 1, 2, 3).map { daysAgo ->
                HabitCompletion(habitId = habit.id, date = today.minus(daysAgo, DateTimeUnit.DAY))
            }

        val streak = habit.calculateStreak(habit.dailyTotals(completions), today)

        assertEquals(HabitStreak(current = 4, longest = 4), streak)
    }

    @Test
    fun keepsActiveStreakFromYesterdayWhenTodayNotYetDone() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)
        val completions =
            listOf(1, 2, 3).map { daysAgo ->
                HabitCompletion(habitId = habit.id, date = today.minus(daysAgo, DateTimeUnit.DAY))
            }

        val streak = habit.calculateStreak(habit.dailyTotals(completions), today)

        assertEquals(HabitStreak(current = 3, longest = 3), streak)
    }

    @Test
    fun resetsCurrentStreakAfterGapWhilePreservingLongest() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)
        val completions =
            listOf(0, 1, 5, 6, 7, 8, 9).map { daysAgo ->
                HabitCompletion(habitId = habit.id, date = today.minus(daysAgo, DateTimeUnit.DAY))
            }

        val streak = habit.calculateStreak(habit.dailyTotals(completions), today)

        assertEquals(HabitStreak(current = 2, longest = 5), streak)
    }

    @Test
    fun requiresFullTargetValueForMeasurableHabitStreak() {
        val habit =
            Habit(
                name = "Read",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.of(100),
                unit = "pages",
                color = HabitColor.VIOLET,
            )
        val completions =
            listOf(
                // Today: 40 + 60 = 100 (goal reached)
                HabitCompletion(habitId = habit.id, value = Fixed.of(40), date = today),
                HabitCompletion(habitId = habit.id, value = Fixed.of(60), date = today),
                // Yesterday: only 50 / 100 (breaks streak)
                HabitCompletion(habitId = habit.id, value = Fixed.of(50), date = today.minus(1, DateTimeUnit.DAY)),
                // 2 and 3 days ago: 100 each (longest = 2)
                HabitCompletion(habitId = habit.id, value = Fixed.of(100), date = today.minus(2, DateTimeUnit.DAY)),
                HabitCompletion(habitId = habit.id, value = Fixed.of(100), date = today.minus(3, DateTimeUnit.DAY)),
            )

        val streak = habit.calculateStreak(habit.dailyTotals(completions), today)

        assertEquals(HabitStreak(current = 1, longest = 2), streak)
    }

    @Test
    fun ignoresSoftDeletedCompletions() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)
        val deletedAt = Instant.parse("2026-12-20T12:00:00Z")
        val completions =
            listOf(
                HabitCompletion(habitId = habit.id, date = today, deletedAt = deletedAt),
                HabitCompletion(habitId = habit.id, date = today.minus(1, DateTimeUnit.DAY), deletedAt = deletedAt),
            )

        val streak = habit.calculateStreak(habit.dailyTotals(completions), today)

        assertEquals(HabitStreak(current = 0, longest = 0), streak)
    }

    @Test
    fun splitDecimalEntriesCountTowardStreakSameAsSingleEntry() {
        val habit =
            Habit(
                name = "Hydrate",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.parse("0.8"),
                unit = "L",
                color = HabitColor.BLUE,
            )
        val splitCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.1"), date = today),
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.7"), date = today),
            )
        val singleCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.8"), date = today),
            )

        assertEquals(
            habit.completedDates(habit.dailyTotals(singleCompletions)),
            habit.completedDates(habit.dailyTotals(splitCompletions)),
        )
        assertEquals(
            habit.calculateStreak(habit.dailyTotals(singleCompletions), today),
            habit.calculateStreak(habit.dailyTotals(splitCompletions), today),
        )
        assertEquals(
            HabitStreak(current = 1, longest = 1),
            habit.calculateStreak(habit.dailyTotals(splitCompletions), today),
        )
    }
}
