package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.sumOfFixed
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

fun Habit.isGoalMet(total: Fixed): Boolean = total > Fixed.ZERO && (targetValue <= Fixed.ZERO || total >= targetValue)

/** Whether adding one more would go over the daily target. Never true for a count without a target. */
fun Habit.isCountGoalMet(total: Fixed): Boolean =
    type == HabitType.COUNT && targetValue > Fixed.ZERO && isGoalMet(total)

fun Habit.dailyTotals(completions: List<HabitCompletion>): Map<LocalDate, Fixed> =
    completions
        .asSequence()
        .filter { it.habitId == id && it.deletedAt == null }
        .groupBy { it.date }
        .mapValues { [_, items] -> items.sumOfFixed { it.value } }

/**
 * Returns visual progress in 0.0..1.0 per date for UI rendering (heatmaps and progress bars).
 */
fun Habit.progressByDate(completions: List<HabitCompletion>): Map<LocalDate, Double> =
    dailyTotals(completions).mapValues { [_, total] ->
        when {
            total <= Fixed.ZERO -> 0.0
            isGoalMet(total) -> 1.0
            else -> (total.raw.toDouble() / targetValue.raw.toDouble()).coerceIn(0.0, 1.0)
        }
    }

fun Habit.lastCompletionAt(
    completions: List<HabitCompletion>,
    date: LocalDate,
): Instant? =
    completions
        .asSequence()
        .filter { it.habitId == id && it.date == date && it.deletedAt == null }
        .maxOfOrNull { it.createdAt }
