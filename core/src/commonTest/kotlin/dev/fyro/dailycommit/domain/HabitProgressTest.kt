package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class HabitProgressTest {
    @Test
    fun sumsMultipleCompletionsPerDayAndClampsProgress() {
        val habit =
            Habit(
                name = "Read",
                type = HabitType.MEASURABLE,
                targetValue = 100.0,
                unit = "pages",
                color = HabitColor.EMERALD,
            )
        val day1 = LocalDate(2026, 12, 18)
        val day2 = LocalDate(2026, 12, 19)
        val day3 = LocalDate(2026, 12, 20)

        val completions =
            listOf(
                HabitCompletion(habitId = habit.id, value = 25.0, date = day1),
                HabitCompletion(habitId = habit.id, value = 25.0, date = day1),
                HabitCompletion(habitId = habit.id, value = 120.0, date = day2),
                HabitCompletion(habitId = habit.id, value = 10.0, date = day3),
            )

        val progress = habit.progressByDate(completions)

        assertEquals(0.5, progress[day1])
        assertEquals(1.0, progress[day2])
        assertEquals(0.1, progress[day3])
    }

    @Test
    fun ignoresDeletedAndOtherHabitCompletions() {
        val habit = Habit(name = "Meditate", color = HabitColor.EMERALD)
        val otherHabit = Habit(name = "Run", color = HabitColor.BLUE)
        val day = LocalDate(2026, 12, 20)
        val deletedAt = Instant.parse("2026-12-20T12:00:00Z")

        val completions =
            listOf(
                HabitCompletion(habitId = habit.id, value = 1.0, date = day, deletedAt = deletedAt),
                HabitCompletion(habitId = otherHabit.id, value = 1.0, date = day),
            )

        assertEquals(emptyMap(), habit.progressByDate(completions))
    }

    @Test
    fun zeroTargetValueReturnsFullProgressWhenCompleted() {
        val habit =
            Habit(
                name = "Freeform journaling",
                type = HabitType.MEASURABLE,
                targetValue = 0.0,
                unit = "words",
                color = HabitColor.EMERALD,
            )
        val day = LocalDate(2026, 12, 20)
        val completions =
            listOf(
                HabitCompletion(habitId = habit.id, value = 250.0, date = day),
            )

        assertEquals(mapOf(day to 1.0), habit.progressByDate(completions))
    }

    @Test
    fun splitDecimalEntriesMatchSingleEquivalentEntry() {
        val habit =
            Habit(
                name = "Hydrate",
                type = HabitType.MEASURABLE,
                targetValue = 0.8,
                unit = "L",
                color = HabitColor.BLUE,
            )
        val day = LocalDate(2026, 12, 20)
        val splitCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = 0.1, date = day),
                HabitCompletion(habitId = habit.id, value = 0.7, date = day),
            )
        val singleCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = 0.8, date = day),
            )

        assertEquals(habit.dailyTotals(singleCompletions), habit.dailyTotals(splitCompletions))
        assertEquals(habit.progressByDate(singleCompletions), habit.progressByDate(splitCompletions))
        assertEquals(true, habit.isGoalMet(0.1 + 0.7))
        assertEquals(false, habit.isGoalMet(0.1 + 0.69))
    }

    @Test
    fun tinyPositiveTargetIsNotMetByZeroOrSmallerPartialTotal() {
        val habit =
            Habit(
                name = "Micro target",
                type = HabitType.MEASURABLE,
                targetValue = 1e-10,
                color = HabitColor.EMERALD,
            )
        val day = LocalDate(2026, 12, 20)
        val recorded = listOf(HabitCompletion(habitId = habit.id, value = 1e-10, date = day))

        assertEquals(false, habit.isGoalMet(0.0))
        assertEquals(false, habit.isGoalMet(1e-11))
        assertEquals(true, habit.isGoalMet(1e-10))
        assertEquals(mapOf(day to 1e-10), habit.dailyTotals(recorded))
        assertEquals(mapOf(day to 1.0), habit.progressByDate(recorded))
    }
}
