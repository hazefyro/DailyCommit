package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

enum class StreakUnit {
    DAYS,
    WEEKS,
}

data class HabitStreak(
    val current: Int,
    val longest: Int,
    val unit: StreakUnit = StreakUnit.DAYS,
)

fun Habit.completedDates(completions: List<HabitCompletion>): Set<LocalDate> =
    dailyTotals(completions)
        .filterValues { total -> isGoalMet(total) }
        .keys

/**
 * Number of days in the given month on which the habit's daily target was met.
 */
fun Habit.completedDaysInMonth(
    year: Int,
    month: Month,
    completions: List<HabitCompletion>,
): Int = completedDates(completions).count { it.year == year && it.month == month }

/**
 * Number of days in the Monday to Sunday week of [date] on which the habit's daily target was met.
 */
fun Habit.completedDaysInWeek(
    date: LocalDate,
    completions: List<HabitCompletion>,
): Int {
    val week = date.startOfWeek()
    return completedDates(completions).count { it.startOfWeek() == week }
}

/**
 * Mondays of the weeks that reached the weekly goal. Empty for habits without one.
 */
fun Habit.completedWeeks(completions: List<HabitCompletion>): Set<LocalDate> =
    when (val frequency = frequency) {
        is HabitFrequency.Weekly -> completedDates(completions).weeksWithDays(frequency.times)
        HabitFrequency.Daily, HabitFrequency.None -> emptySet()
    }

/**
 * Counts consecutive days for daily habits and consecutive weeks for weekly ones.
 * The running day or week does not break the streak before it ends.
 *
 * @return null for a habit without a goal, which has no streak.
 */
fun Habit.calculateStreak(
    completions: List<HabitCompletion>,
    today: LocalDate,
): HabitStreak? {
    val completed = completedDates(completions)
    return when (val frequency = frequency) {
        HabitFrequency.Daily -> {
            HabitStreak(
                current = computeCurrentStreak(completed, today, DateTimeUnit.DAY),
                longest = computeLongestStreak(completed, DateTimeUnit.DAY),
                unit = StreakUnit.DAYS,
            )
        }

        is HabitFrequency.Weekly -> {
            val completedWeeks = completed.weeksWithDays(frequency.times)
            HabitStreak(
                current = computeCurrentStreak(completedWeeks, today.startOfWeek(), DateTimeUnit.WEEK),
                longest = computeLongestStreak(completedWeeks, DateTimeUnit.WEEK),
                unit = StreakUnit.WEEKS,
            )
        }

        HabitFrequency.None -> {
            null
        }
    }
}

private fun Set<LocalDate>.weeksWithDays(minimum: Int): Set<LocalDate> =
    groupingBy { it.startOfWeek() }
        .eachCount()
        .filterValues { days -> days >= minimum }
        .keys

private fun LocalDate.startOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

private fun computeCurrentStreak(
    completedPeriods: Set<LocalDate>,
    currentPeriod: LocalDate,
    period: DateTimeUnit.DateBased,
): Int {
    var cursor = if (currentPeriod in completedPeriods) currentPeriod else currentPeriod.minus(1, period)
    var streak = 0
    while (cursor in completedPeriods) {
        streak++
        cursor = cursor.minus(1, period)
    }
    return streak
}

private fun computeLongestStreak(
    completedPeriods: Set<LocalDate>,
    period: DateTimeUnit.DateBased,
): Int {
    var longest = 0
    var current = 0
    var previous: LocalDate? = null

    for (start in completedPeriods.sorted()) {
        current = if (previous?.plus(1, period) == start) current + 1 else 1
        longest = maxOf(longest, current)
        previous = start
    }
    return longest
}
