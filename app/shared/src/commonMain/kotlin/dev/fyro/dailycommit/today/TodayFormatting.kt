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
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.amount_of_goal
import dev.fyro.dailycommit.resources.amount_of_goal_with_unit
import dev.fyro.dailycommit.resources.amount_today
import dev.fyro.dailycommit.resources.amount_with_unit
import dev.fyro.dailycommit.resources.day_completed
import dev.fyro.dailycommit.resources.day_missed
import dev.fyro.dailycommit.resources.day_no_entry
import dev.fyro.dailycommit.resources.day_partial
import dev.fyro.dailycommit.resources.day_upcoming
import dev.fyro.dailycommit.resources.quick_action_commit
import dev.fyro.dailycommit.resources.quick_action_done
import dev.fyro.dailycommit.resources.quick_action_log
import dev.fyro.dailycommit.resources.quick_action_log_unit
import dev.fyro.dailycommit.resources.streak_days
import dev.fyro.dailycommit.resources.today_entry_failed
import dev.fyro.dailycommit.resources.today_status_completed
import dev.fyro.dailycommit.resources.today_status_not_done
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.StringResource

private const val DAYS_IN_WEEK = 7

internal fun weekDatesFor(today: LocalDate): List<LocalDate> {
    val monday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
    return List(DAYS_IN_WEEK) { offset -> monday.plus(offset, DateTimeUnit.DAY) }
}

internal val TodayError.message: StringResource
    get() =
        when (this) {
            TodayError.ENTRY_NOT_SAVED -> Res.string.today_entry_failed
        }

/** The texts of [dayStatusText] that do not depend on the amount. */
internal val DAY_STATUS_TEXTS: List<StringResource> =
    listOf(Res.string.day_completed, Res.string.day_missed, Res.string.day_no_entry, Res.string.day_upcoming)

/** The state of a day as a part of a longer description. */
internal fun dayStatusText(day: HabitDayState): UiText =
    when (day.status) {
        DayStatus.COMPLETE -> uiText(Res.string.day_completed)
        DayStatus.PARTIAL -> uiText(Res.string.day_partial, day.total)
        DayStatus.MISSED -> uiText(Res.string.day_missed)
        DayStatus.REST -> uiText(Res.string.day_no_entry)
        DayStatus.FUTURE -> uiText(Res.string.day_upcoming)
    }

internal fun Habit.withUnit(value: Fixed): UiText =
    unit?.let { uiText(Res.string.amount_with_unit, value, it) } ?: plainText(value.toString())

internal fun Habit.ofTarget(value: Fixed): UiText =
    unit?.let { uiText(Res.string.amount_of_goal_with_unit, value, targetValue, it) }
        ?: uiText(Res.string.amount_of_goal, value, targetValue)

/** Today's amount, or null for a habit that is only done or not done. */
internal fun formatTodayAmount(
    habit: Habit,
    todayTotal: Fixed,
): UiText? =
    when {
        habit.type == HabitType.BOOLEAN -> null
        habit.targetValue > Fixed.ZERO -> habit.ofTarget(todayTotal)
        else -> uiText(Res.string.amount_today, habit.withUnit(todayTotal))
    }

/** First line under the name in Week and Compact. Null when [habitPeriodStats] say enough. */
internal fun formatHabitSubtitle(item: TodayHabitItem): UiText? {
    val streak = item.streak
    return when {
        item.habit.type != HabitType.BOOLEAN -> formatTodayAmount(item.habit, item.todayTotal)
        item.habit.frequency != HabitFrequency.Daily -> null
        streak != null && streak.current > 0 -> uiTextFor(streak.current, Res.plurals.streak_days)
        item.isCompletedToday -> uiText(Res.string.today_status_completed)
        else -> uiText(Res.string.today_status_not_done)
    }
}

/** The weekly or monthly stats of a habit without a daily schedule. */
internal fun habitPeriodStats(
    item: TodayHabitItem,
    includeZeroStreak: Boolean = false,
): List<HabitCardStat> =
    if (item.habit.frequency == HabitFrequency.Daily) {
        emptyList()
    } else {
        habitCardStats(item).filter { stat ->
            when (stat.kind) {
                HabitCardStatKind.THIS_WEEK, HabitCardStatKind.THIS_MONTH -> true
                HabitCardStatKind.STREAK -> includeZeroStreak || (item.streak != null && item.streak.current > 0)
                HabitCardStatKind.BEST -> false
            }
        }
    }

internal fun formatQuickActionLabel(
    habit: Habit,
    isDone: Boolean,
    wide: Boolean,
): UiText? {
    val unit = habit.unit?.trim()?.takeIf { it.isNotEmpty() && wide }
    return when (habit.type) {
        HabitType.BOOLEAN -> {
            uiText(if (isDone) Res.string.quick_action_done else Res.string.quick_action_commit)
        }

        HabitType.COUNT -> {
            if (!isDone && unit != null) uiText(Res.string.amount_with_unit, 1, unit) else null
        }

        HabitType.MEASURABLE -> {
            if (unit != null) uiText(Res.string.quick_action_log_unit, unit) else uiText(Res.string.quick_action_log)
        }
    }
}
