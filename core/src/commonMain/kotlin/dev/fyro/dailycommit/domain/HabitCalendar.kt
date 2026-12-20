package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus

enum class DayStatus {
    COMPLETE,
    PARTIAL,
    MISSED,
    FUTURE,
}

data class HabitDayState(
    val date: LocalDate,
    val total: Double,
    val progress: Double,
    val status: DayStatus,
    val isToday: Boolean,
)

fun Habit.dayState(
    date: LocalDate,
    completions: List<HabitCompletion>,
    today: LocalDate,
): HabitDayState = buildDayState(date = date, recordedTotal = dailyTotals(completions)[date], today = today)

fun Habit.monthOverview(
    year: Int,
    month: Month,
    completions: List<HabitCompletion>,
    today: LocalDate,
): List<HabitDayState> {
    val totals = dailyTotals(completions)
    val firstDay = LocalDate(year, month, 1)
    val nextMonthFirstDay = firstDay.plus(1, DateTimeUnit.MONTH)

    return buildList {
        var current = firstDay
        while (current < nextMonthFirstDay) {
            add(buildDayState(date = current, recordedTotal = totals[current], today = today))
            current = current.plus(1, DateTimeUnit.DAY)
        }
    }
}

private fun Habit.buildDayState(
    date: LocalDate,
    recordedTotal: Double?,
    today: LocalDate,
): HabitDayState {
    val total = recordedTotal ?: 0.0
    val progress =
        when {
            recordedTotal == null || total <= 0.0 -> 0.0
            isGoalMet(total) -> 1.0
            else -> (total / targetValue).coerceIn(0.0, 1.0)
        }
    val status =
        when {
            date > today -> DayStatus.FUTURE
            recordedTotal == null -> DayStatus.MISSED
            isGoalMet(total) -> DayStatus.COMPLETE
            total > 0.0 -> DayStatus.PARTIAL
            else -> DayStatus.MISSED
        }
    return HabitDayState(
        date = date,
        total = total,
        progress = progress,
        status = status,
        isToday = date == today,
    )
}
