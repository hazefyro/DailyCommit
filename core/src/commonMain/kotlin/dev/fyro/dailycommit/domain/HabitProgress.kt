package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate

fun Habit.dailyTotals(completions: List<HabitCompletion>): Map<LocalDate, Double> =
    completions
        .asSequence()
        .filter { it.habitId == id && it.deletedAt == null }
        .groupBy { it.date }
        .mapValues { [_, items] -> items.sumOf { it.value } }

fun Habit.progressByDate(completions: List<HabitCompletion>): Map<LocalDate, Double> =
    dailyTotals(completions).mapValues { [_, total] ->
        when {
            total <= 0.0 -> 0.0
            targetValue <= 0.0 -> 1.0
            else -> (total / targetValue).coerceIn(0.0, 1.0)
        }
    }
