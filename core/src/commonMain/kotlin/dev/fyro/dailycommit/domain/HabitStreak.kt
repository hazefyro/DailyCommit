package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class HabitStreak(
    val current: Int,
    val longest: Int,
)

fun Habit.completedDates(completions: List<HabitCompletion>): Set<LocalDate> =
    dailyTotals(completions)
        .filterValues { total ->
            if (targetValue > 0.0) total >= targetValue else total > 0.0
        }.keys

fun Habit.calculateStreak(
    completions: List<HabitCompletion>,
    today: LocalDate,
): HabitStreak {
    val completed = completedDates(completions)
    if (completed.isEmpty()) return HabitStreak(current = 0, longest = 0)

    return HabitStreak(
        current = computeCurrentStreak(completed, today),
        longest = computeLongestStreak(completed),
    )
}

private fun computeCurrentStreak(
    completed: Set<LocalDate>,
    today: LocalDate,
): Int {
    var cursor =
        when {
            today in completed -> today
            today.minus(1, DateTimeUnit.DAY) in completed -> today.minus(1, DateTimeUnit.DAY)
            else -> return 0
        }

    var streak = 0
    while (cursor in completed) {
        streak++
        cursor = cursor.minus(1, DateTimeUnit.DAY)
    }
    return streak
}

private fun computeLongestStreak(completed: Set<LocalDate>): Int {
    val sorted = completed.sorted()
    var longest = 1
    var current = 1

    for (index in 1 until sorted.size) {
        val expectedNext = sorted[index - 1].plus(1, DateTimeUnit.DAY)
        if (sorted[index] == expectedNext) {
            current++
            if (current > longest) longest = current
        } else {
            current = 1
        }
    }
    return longest
}
