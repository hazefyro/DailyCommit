package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.amount_of_goal
import dev.fyro.dailycommit.resources.day_description
import dev.fyro.dailycommit.resources.day_description_today
import dev.fyro.dailycommit.resources.details_best
import dev.fyro.dailycommit.resources.details_done
import dev.fyro.dailycommit.resources.details_not_yet
import dev.fyro.dailycommit.resources.details_streak
import dev.fyro.dailycommit.resources.details_this_month
import dev.fyro.dailycommit.resources.details_this_week
import dev.fyro.dailycommit.resources.details_today
import dev.fyro.dailycommit.resources.goal_amount_a_day
import dev.fyro.dailycommit.resources.goal_amount_any_day
import dev.fyro.dailycommit.resources.goal_amount_times_a_week
import dev.fyro.dailycommit.resources.goal_any_day
import dev.fyro.dailycommit.resources.goal_every_day
import dev.fyro.dailycommit.resources.goal_times_a_week
import dev.fyro.dailycommit.resources.times
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.formatFullDate
import dev.fyro.dailycommit.text.formatMonth
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import dev.fyro.dailycommit.today.dayStatusText
import dev.fyro.dailycommit.today.withUnit
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.StringResource

internal enum class HabitStatKind(
    val label: StringResource,
) {
    TODAY(Res.string.details_today),
    THIS_WEEK(Res.string.details_this_week),
    THIS_MONTH(Res.string.details_this_month),
    STREAK(Res.string.details_streak),
    BEST(Res.string.details_best),
}

internal data class HabitStat(
    val kind: HabitStatKind,
    val value: UiText,
)

internal val Habit.hasDailyAmount: Boolean
    get() = type != HabitType.BOOLEAN && targetValue > Fixed.ZERO

internal fun formatHabitTarget(habit: Habit): UiText {
    val amount = if (habit.hasDailyAmount) habit.withUnit(habit.targetValue) else null
    return when (val frequency = habit.frequency) {
        HabitFrequency.Daily -> {
            if (amount == null) uiText(Res.string.goal_every_day) else uiText(Res.string.goal_amount_a_day, amount)
        }

        is HabitFrequency.Weekly -> {
            val times = frequency.times
            if (amount == null) {
                uiTextFor(times, Res.plurals.goal_times_a_week)
            } else {
                uiTextFor(times, Res.plurals.goal_amount_times_a_week, times, amount)
            }
        }

        HabitFrequency.None -> {
            if (amount == null) uiText(Res.string.goal_any_day) else uiText(Res.string.goal_amount_any_day, amount)
        }
    }
}

internal fun habitStats(uiState: HabitDetailsUiState): List<HabitStat> =
    buildList {
        add(HabitStat(HabitStatKind.TODAY, formatTodayValue(uiState)))
        when (val frequency = uiState.habit.frequency) {
            HabitFrequency.Daily -> {}

            is HabitFrequency.Weekly -> {
                val progress = uiText(Res.string.amount_of_goal, uiState.completedThisWeek, frequency.times)
                add(HabitStat(HabitStatKind.THIS_WEEK, progress))
            }

            HabitFrequency.None -> {
                add(HabitStat(HabitStatKind.THIS_MONTH, uiTextFor(uiState.completedThisMonth, Res.plurals.times)))
            }
        }
        uiState.streak?.let { streak ->
            add(HabitStat(HabitStatKind.STREAK, formatStreakLength(streak.current, streak.unit)))
            add(HabitStat(HabitStatKind.BEST, formatStreakLength(streak.longest, streak.unit)))
        }
    }

private fun formatTodayValue(uiState: HabitDetailsUiState): UiText {
    val habit = uiState.habit
    // The unit is next to the target above the stats, so only habits without a target need it here.
    return when {
        habit.type == HabitType.BOOLEAN -> {
            uiText(if (uiState.isCompletedToday) Res.string.details_done else Res.string.details_not_yet)
        }

        habit.hasDailyAmount -> {
            uiText(Res.string.amount_of_goal, uiState.todayTotal, habit.targetValue)
        }

        else -> {
            habit.withUnit(uiState.todayTotal)
        }
    }
}

internal fun formatDayDescription(day: HabitDayState): UiText {
    val description = if (day.isToday) Res.string.day_description_today else Res.string.day_description
    return uiText(description, formatFullDate(day.date), dayStatusText(day))
}
