package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * What one tap on the button of [habit] saves: a yes/no habit switches between done and not done, a count grows by
 * one up to its target. A measured habit needs an amount first, so nothing happens.
 */
suspend fun HabitRepository.saveQuickEntry(
    habit: Habit,
    date: LocalDate,
    at: Instant = Clock.System.now(),
) {
    when (habit.type) {
        HabitType.BOOLEAN -> toggleBooleanCompletion(habitId = habit.id, date = date, at = at)
        HabitType.COUNT -> addOneTowardGoal(habitId = habit.id, date = date, at = at)
        HabitType.MEASURABLE -> Unit
    }
}
