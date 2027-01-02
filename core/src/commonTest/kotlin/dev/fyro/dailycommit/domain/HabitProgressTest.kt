package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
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
                targetValue = Fixed.of(100),
                unit = "pages",
                color = HabitColor.EMERALD,
            )
        val day1 = LocalDate(2026, 12, 18)
        val day2 = LocalDate(2026, 12, 19)
        val day3 = LocalDate(2026, 12, 20)

        val completions =
            listOf(
                HabitCompletion(habitId = habit.id, value = Fixed.of(25), date = day1),
                HabitCompletion(habitId = habit.id, value = Fixed.of(25), date = day1),
                HabitCompletion(habitId = habit.id, value = Fixed.of(120), date = day2),
                HabitCompletion(habitId = habit.id, value = Fixed.of(10), date = day3),
            )

        val progress = habit.dailyTotals(completions).mapValues { habit.progressOf(it.value) }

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
                HabitCompletion(habitId = habit.id, value = Fixed.ONE, date = day, deletedAt = deletedAt),
                HabitCompletion(habitId = otherHabit.id, value = Fixed.ONE, date = day),
            )

        assertEquals(emptyMap(), habit.dailyTotals(completions))
        assertEquals(mapOf(otherHabit.id to mapOf(day to Fixed.ONE)), completions.dailyTotalsByHabit())
    }

    @Test
    fun anyEntryCompletesAYesNoHabit() {
        val run = Habit(name = "Run", type = HabitType.MEASURABLE, targetValue = Fixed.of(5), unit = "km")
        val half = Fixed.parse("0.5")
        assertEquals(false, run.isGoalMet(half))

        val check = run.edit(type = HabitType.BOOLEAN)

        assertEquals(true, check.isGoalMet(half))
        assertEquals(1.0, check.progressOf(half))
        assertEquals(false, check.isGoalMet(Fixed.ZERO))
    }

    @Test
    fun zeroTargetValueReturnsFullProgressWhenCompleted() {
        val habit =
            Habit(
                name = "Freeform journaling",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.ZERO,
                unit = "words",
                color = HabitColor.EMERALD,
            )

        assertEquals(1.0, habit.progressOf(Fixed.of(250)))
        assertEquals(0.0, habit.progressOf(Fixed.ZERO))
    }

    @Test
    fun splitDecimalEntriesMatchSingleEquivalentEntryExactly() {
        val habit =
            Habit(
                name = "Hydrate",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.parse("0.8"),
                unit = "L",
                color = HabitColor.BLUE,
            )
        val day = LocalDate(2026, 12, 20)
        val splitCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.1"), date = day),
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.7"), date = day),
            )
        val singleCompletions =
            listOf(
                HabitCompletion(habitId = habit.id, value = Fixed.parse("0.8"), date = day),
            )

        assertEquals(habit.dailyTotals(singleCompletions), habit.dailyTotals(splitCompletions))
        assertEquals(true, habit.isGoalMet(Fixed.parse("0.1") + Fixed.parse("0.7")))
        assertEquals(false, habit.isGoalMet(Fixed.parse("0.1") + Fixed.parse("0.69")))
    }

    @Test
    fun smallestPositiveTargetIsNotMetByZero() {
        val habit =
            Habit(
                name = "Micro target",
                type = HabitType.MEASURABLE,
                targetValue = Fixed(1L),
                color = HabitColor.EMERALD,
            )
        val day = LocalDate(2026, 12, 20)
        val recorded = listOf(HabitCompletion(habitId = habit.id, value = Fixed(1L), date = day))

        assertEquals(false, habit.isGoalMet(Fixed.ZERO))
        assertEquals(true, habit.isGoalMet(Fixed(1L)))
        assertEquals(mapOf(day to Fixed(1L)), habit.dailyTotals(recorded))
        assertEquals(1.0, habit.progressOf(Fixed(1L)))
    }
}
