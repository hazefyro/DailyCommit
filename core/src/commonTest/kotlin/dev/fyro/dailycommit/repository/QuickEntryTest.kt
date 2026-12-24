package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickEntryTest {
    private val today = LocalDate(2026, 12, 24)

    private suspend fun totalAfterTaps(
        habit: Habit,
        taps: Int,
    ): Fixed? {
        val repository = InMemoryHabitRepository(initialHabits = listOf(habit))
        repeat(taps) { repository.saveQuickEntry(habit, today) }
        return repository.getDailyTotals()[habit.id]?.get(today)
    }

    @Test
    fun yesNoHabitSwitchesBetweenDoneAndNotDone() =
        runTest {
            val habit = Habit(name = "Read")

            assertEquals(Fixed.ONE, totalAfterTaps(habit, taps = 1))
            assertEquals(null, totalAfterTaps(habit, taps = 2))
        }

    @Test
    fun countGrowsUpToItsTarget() =
        runTest {
            val habit = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(2))

            assertEquals(Fixed.ONE, totalAfterTaps(habit, taps = 1))
            assertEquals(Fixed.of(2), totalAfterTaps(habit, taps = 3))
        }

    @Test
    fun measuredHabitSavesNothingWithoutAnAmount() =
        runTest {
            val habit = Habit(name = "Run", type = HabitType.MEASURABLE, targetValue = Fixed.of(5))

            assertEquals(null, totalAfterTaps(habit, taps = 1))
        }
}
