package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7

enum class StreakUnit {
    DAYS,
    WEEKS,
}

data class HabitStreak(
    val current: Int,
    val longest: Int,
    val unit: StreakUnit = StreakUnit.DAYS,
)

fun Habit.completedDates(totals: DailyTotals): Set<LocalDate> = totals.filterValues { total -> isGoalMet(total) }.keys

private fun Habit.isCompletedOn(
    date: LocalDate,
    totals: DailyTotals,
): Boolean = totals[date]?.let(::isGoalMet) ?: false

/**
 * Number of days in the given month on which the habit's daily target was met.
 */
fun Habit.completedDaysInMonth(
    year: Int,
    month: Month,
    totals: DailyTotals,
): Int = YearMonth(year, month).days.count { day -> isCompletedOn(day, totals) }

/**
 * Number of days in the Monday to Sunday week of [date] on which the habit's daily target was met.
 */
fun Habit.completedDaysInWeek(
    date: LocalDate,
    totals: DailyTotals,
): Int {
    val monday = date.startOfWeek()
    return (0..<DAYS_IN_WEEK).count { offset -> isCompletedOn(monday.plus(offset, DateTimeUnit.DAY), totals) }
}

/** Whether the Monday to Sunday week of [date] reached the weekly goal. Always false for habits without one. */
fun Habit.isWeeklyGoalMet(
    date: LocalDate,
    totals: DailyTotals,
): Boolean =
    when (val frequency = frequency) {
        is HabitFrequency.Weekly -> completedDaysInWeek(date, totals) >= frequency.times
        HabitFrequency.Daily, HabitFrequency.None -> false
    }

/**
 * Counts consecutive days for daily habits and consecutive weeks for weekly ones.
 * The running day or week does not break the streak before it ends.
 *
 * @return null for a habit without a goal, which has no streak.
 */
fun Habit.calculateStreak(
    totals: DailyTotals,
    today: LocalDate,
): HabitStreak? {
    val completed = completedDates(totals)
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

internal fun LocalDate.startOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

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
