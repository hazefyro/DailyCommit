package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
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

internal fun formatTodayDate(date: LocalDate): String =
    "${fullWeekdayLabel(date.dayOfWeek)}, ${fullMonthLabel(date.month)} ${date.day}"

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

internal fun formatHabitCompactSubtitle(
    habit: Habit,
    todayTotal: Fixed,
    isCompletedToday: Boolean,
    streak: HabitStreak?,
): String {
    val unitSuffix = habit.unit?.let { " $it" }.orEmpty()
    return when (habit.type) {
        HabitType.BOOLEAN -> {
            when {
                streak != null && streak.current > 0 -> formatCurrentStreak(streak)
                isCompletedToday -> "Completed today"
                else -> "Not done yet"
            }
        }

        HabitType.COUNT, HabitType.MEASURABLE -> {
            if (habit.targetValue > Fixed.ZERO) {
                "$todayTotal / ${habit.targetValue}$unitSuffix"
            } else {
                "$todayTotal$unitSuffix"
            }
        }
    }
}

private fun formatCurrentStreak(streak: HabitStreak): String =
    when (streak.unit) {
        StreakUnit.DAYS -> "${streak.current} day streak"
        StreakUnit.WEEKS -> "${streak.current} week streak"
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
