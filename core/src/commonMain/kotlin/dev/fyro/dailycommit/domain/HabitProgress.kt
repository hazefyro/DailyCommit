package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round
import kotlin.time.Instant

private const val GOAL_ABSOLUTE_TOLERANCE = 1e-9
private const val GOAL_RELATIVE_TOLERANCE = 1e-12
private const val GOAL_SMALL_TARGET_RATIO = 1e-6
private const val DECIMAL_DISPLAY_SCALE = 1_000_000.0
private const val MAX_SCALABLE_VALUE = 1e12

fun Habit.isGoalMet(total: Double): Boolean {
    if (!total.isFinite() || !targetValue.isFinite() || total <= 0.0) return false
    return if (targetValue > 0.0) {
        val tolerance =
            min(GOAL_ABSOLUTE_TOLERANCE, abs(targetValue) * GOAL_SMALL_TARGET_RATIO)
                .coerceAtLeast(abs(targetValue) * GOAL_RELATIVE_TOLERANCE)
        total + tolerance >= targetValue
    } else {
        true
    }
}

fun Habit.dailyTotals(completions: List<HabitCompletion>): Map<LocalDate, Double> =
    completions
        .asSequence()
        .filter { it.habitId == id && it.deletedAt == null }
        .groupBy { it.date }
        .mapValues { [_, items] -> normalizeDecimalSum(items.sumOf { it.value }) }

fun Habit.progressByDate(completions: List<HabitCompletion>): Map<LocalDate, Double> =
    dailyTotals(completions).mapValues { [_, total] ->
        when {
            total <= 0.0 -> 0.0
            isGoalMet(total) -> 1.0
            else -> (total / targetValue).coerceIn(0.0, 1.0)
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

private fun normalizeDecimalSum(value: Double): Double {
    if (!value.isFinite() || value == 0.0 || abs(value) > MAX_SCALABLE_VALUE) return value
    val rounded = round(value * DECIMAL_DISPLAY_SCALE) / DECIMAL_DISPLAY_SCALE
    val snapTolerance = min(GOAL_ABSOLUTE_TOLERANCE, abs(value) * GOAL_SMALL_TARGET_RATIO)
    return if (rounded != 0.0 && abs(value - rounded) <= snapTolerance) rounded else value
}
