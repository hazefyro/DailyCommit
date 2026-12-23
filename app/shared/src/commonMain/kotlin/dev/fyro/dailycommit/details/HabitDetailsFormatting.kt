package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.today.dayStatusLabel
import dev.fyro.dailycommit.today.formatTodayDate
import dev.fyro.dailycommit.today.fullMonthLabel
import kotlinx.datetime.YearMonth

internal enum class HabitStatKind(
    val label: String,
) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    STREAK("Streak"),
    BEST("Best"),
}

internal data class HabitStat(
    val kind: HabitStatKind,
    val value: String,
)

internal val Habit.hasDailyAmount: Boolean
    get() = type != HabitType.BOOLEAN && targetValue > Fixed.ZERO

internal fun formatHabitTarget(habit: Habit): String {
    val amount = if (habit.hasDailyAmount) habit.withUnit(habit.targetValue) else null
    if (amount != null && habit.frequency == HabitFrequency.Daily) return "$amount a day"

    val frequency =
        when (val frequency = habit.frequency) {
            HabitFrequency.Daily -> "Every day"
            is HabitFrequency.Weekly -> if (frequency.times == 1) "Once a week" else "${frequency.times} times a week"
            HabitFrequency.None -> "Any day"
        }
    return if (amount == null) frequency else "$amount, ${frequency.replaceFirstChar { it.lowercase() }}"
}

internal fun habitStats(uiState: HabitDetailsUiState): List<HabitStat> =
    buildList {
        add(HabitStat(HabitStatKind.TODAY, formatTodayValue(uiState)))
        when (val frequency = uiState.habit.frequency) {
            HabitFrequency.Daily -> {}

            is HabitFrequency.Weekly -> {
                add(HabitStat(HabitStatKind.THIS_WEEK, "${uiState.completedThisWeek} / ${frequency.times}"))
            }

            HabitFrequency.None -> {
                add(HabitStat(HabitStatKind.THIS_MONTH, formatTimes(uiState.completedThisMonth)))
            }
        }
        uiState.streak?.let { streak ->
            add(HabitStat(HabitStatKind.STREAK, formatStreakLength(streak.current, streak.unit)))
            add(HabitStat(HabitStatKind.BEST, formatStreakLength(streak.longest, streak.unit)))
        }
    }

private fun formatTodayValue(uiState: HabitDetailsUiState): String {
    val habit = uiState.habit
    // The unit is next to the target above the stats, so only habits without a target need it here.
    return when {
        habit.type == HabitType.BOOLEAN -> if (uiState.isCompletedToday) "Done" else "Not yet"
        habit.hasDailyAmount -> "${uiState.todayTotal} / ${habit.targetValue}"
        else -> habit.withUnit(uiState.todayTotal)
    }
}

private fun Habit.withUnit(value: Fixed): String = "$value${unit?.let { " $it" }.orEmpty()}"

private fun formatTimes(count: Int): String = if (count == 1) "1 time" else "$count times"

internal fun formatMonth(month: YearMonth): String = "${fullMonthLabel(month.month)} ${month.year}"

internal fun formatDayDescription(day: HabitDayState): String {
    val today = if (day.isToday) "Today, " else ""
    return "$today${formatTodayDate(day.date)}, ${dayStatusLabel(day)}"
}
