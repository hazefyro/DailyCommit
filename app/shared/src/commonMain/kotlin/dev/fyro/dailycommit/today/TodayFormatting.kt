package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.components.HabitCardStat
import dev.fyro.dailycommit.components.HabitCardStatKind
import dev.fyro.dailycommit.components.habitCardStats
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7

internal fun weekDatesFor(today: LocalDate): List<LocalDate> {
    val monday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
    return List(DAYS_IN_WEEK) { offset -> monday.plus(offset, DateTimeUnit.DAY) }
}

/** Adds the year when [date] is not in the year of [today]. */
internal fun formatTodayDate(
    date: LocalDate,
    today: LocalDate = date,
): String {
    val day = "${fullWeekdayLabel(date.dayOfWeek)}, ${fullMonthLabel(date.month)} ${date.day}"
    return if (date.year == today.year) day else "$day, ${date.year}"
}

internal fun shortWeekdayLabel(dayOfWeek: DayOfWeek): String =
    when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }

internal fun dayStatusLabel(day: HabitDayState): String =
    when (day.status) {
        DayStatus.COMPLETE -> "completed"
        DayStatus.PARTIAL -> "partial, ${day.total}"
        DayStatus.MISSED -> "missed"
        DayStatus.REST -> "no entry"
        DayStatus.FUTURE -> "upcoming"
    }

/** Today's amount, or null for a habit that is only done or not done. */
internal fun formatTodayAmount(
    habit: Habit,
    todayTotal: Fixed,
): String? {
    val unitSuffix = habit.unit?.let { " $it" }.orEmpty()
    return when {
        habit.type == HabitType.BOOLEAN -> null
        habit.targetValue > Fixed.ZERO -> "$todayTotal / ${habit.targetValue}$unitSuffix"
        else -> "$todayTotal$unitSuffix today"
    }
}

/** First line under the name in Week and Compact. Null when [habitPeriodStats] say enough. */
internal fun formatHabitSubtitle(item: TodayHabitItem): String? {
    val streak = item.streak
    return when {
        item.habit.type != HabitType.BOOLEAN -> formatTodayAmount(item.habit, item.todayTotal)
        item.habit.frequency != HabitFrequency.Daily -> null
        streak != null && streak.current > 0 -> "${streak.current} day streak"
        item.isCompletedToday -> "Completed today"
        else -> "Not done yet"
    }
}

/** The weekly or monthly stats of a habit without a daily schedule. */
internal fun habitPeriodStats(item: TodayHabitItem): List<HabitCardStat> =
    if (item.habit.frequency == HabitFrequency.Daily) {
        emptyList()
    } else {
        habitCardStats(item).filter { stat ->
            when (stat.kind) {
                HabitCardStatKind.THIS_WEEK, HabitCardStatKind.THIS_MONTH -> true
                HabitCardStatKind.STREAK -> item.streak != null && item.streak.current > 0
                HabitCardStatKind.BEST -> false
            }
        }
    }

internal fun formatQuickActionLabel(
    habit: Habit,
    isCompletedToday: Boolean,
    wide: Boolean,
): String? {
    val unit = habit.unit?.trim()?.takeIf { it.isNotEmpty() }
    return when (habit.type) {
        HabitType.BOOLEAN -> if (isCompletedToday) "Done" else "Commit"
        HabitType.COUNT -> if (wide && unit != null) "1 $unit" else null
        HabitType.MEASURABLE -> if (wide && unit != null) "Log $unit" else "Log"
    }
}

private fun fullWeekdayLabel(dayOfWeek: DayOfWeek): String =
    when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }

internal fun shortMonthLabel(month: Month): String = fullMonthLabel(month).take(3)

internal fun fullMonthLabel(month: Month): String =
    when (month) {
        Month.JANUARY -> "January"
        Month.FEBRUARY -> "February"
        Month.MARCH -> "March"
        Month.APRIL -> "April"
        Month.MAY -> "May"
        Month.JUNE -> "June"
        Month.JULY -> "July"
        Month.AUGUST -> "August"
        Month.SEPTEMBER -> "September"
        Month.OCTOBER -> "October"
        Month.NOVEMBER -> "November"
        Month.DECEMBER -> "December"
    }
