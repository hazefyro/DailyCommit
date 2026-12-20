package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.activeHabits
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

data class DailySummary(
    val date: LocalDate,
    val completedCount: Int,
    val totalCount: Int,
    val completedHabitIds: Set<Uuid>,
) {
    val completionRate: Double
        get() = if (totalCount == 0) 0.0 else completedCount.toDouble() / totalCount

    val isAllCompleted: Boolean
        get() = totalCount > 0 && completedCount == totalCount
}

/**
 * Computes daily completion progress across active habits only (ignoring archived and deleted habits).
 */
fun List<Habit>.dailySummary(
    completions: List<HabitCompletion>,
    date: LocalDate,
): DailySummary {
    val active = activeHabits()
    val completedIds =
        active
            .filter { habit ->
                val total = habit.dailyTotals(completions)[date] ?: return@filter false
                habit.isGoalMet(total)
            }.map { it.id }
            .toSet()

    return DailySummary(
        date = date,
        completedCount = completedIds.size,
        totalCount = active.size,
        completedHabitIds = completedIds,
    )
}
