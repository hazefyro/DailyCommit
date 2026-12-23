package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

enum class DayStatus {
    COMPLETE,
    PARTIAL,
    MISSED,

    /** No entry, on a day that did not require one, such as any day of a weekly habit. */
    REST,
    FUTURE,
}

data class HabitDayState(
    val date: LocalDate,
    val total: Fixed,
    val progress: Double,
    val status: DayStatus,
    val isToday: Boolean,
)

fun Habit.dayState(
    date: LocalDate,
    completions: List<HabitCompletion>,
    today: LocalDate,
): HabitDayState = buildDayState(date = date, total = dailyTotals(completions)[date] ?: Fixed.ZERO, today = today)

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
            add(buildDayState(date = current, total = totals[current] ?: Fixed.ZERO, today = today))
            current = current.plus(1, DateTimeUnit.DAY)
        }
    }
}

/**
 * The day the habit was created or the day of its first entry, whichever is earlier.
 * Earlier days cannot have been missed.
 */
fun Habit.firstTrackedDate(
    completions: List<HabitCompletion>,
    timeZone: TimeZone,
): LocalDate {
    val createdOn = createdAt.toLocalDateTime(timeZone).date
    val firstEntry = dailyTotals(completions).keys.minOrNull() ?: return createdOn
    return minOf(createdOn, firstEntry)
}

/**
 * Turns a missed day into a rest day when it could not have been missed: today can still be done, and nothing
 * was expected before [trackedSince].
 */
fun HabitDayState.withoutUnfairMiss(trackedSince: LocalDate): HabitDayState =
    if (status == DayStatus.MISSED && (isToday || date < trackedSince)) copy(status = DayStatus.REST) else this

private fun Habit.buildDayState(
    date: LocalDate,
    total: Fixed,
    today: LocalDate,
): HabitDayState {
    val progress =
        when {
            total <= Fixed.ZERO -> 0.0
            isGoalMet(total) -> 1.0
            else -> (total.raw.toDouble() / targetValue.raw.toDouble()).coerceIn(0.0, 1.0)
        }
    val status =
        when {
            date > today -> DayStatus.FUTURE
            isGoalMet(total) -> DayStatus.COMPLETE
            total > Fixed.ZERO -> DayStatus.PARTIAL
            frequency == HabitFrequency.Daily -> DayStatus.MISSED
            else -> DayStatus.REST
        }
    return HabitDayState(
        date = date,
        total = total,
        progress = progress,
        status = status,
        isToday = date == today,
    )
}
