package dev.fyro.dailycommit.widget

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.components.defaultActionContentDescription
import dev.fyro.dailycommit.components.defaultActionLabel
import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.amount_of_goal
import dev.fyro.dailycommit.resources.days_of_weekly_goal
import dev.fyro.dailycommit.resources.times
import dev.fyro.dailycommit.resources.times_this_month
import dev.fyro.dailycommit.resources.widget_archived
import dev.fyro.dailycommit.resources.widget_choose_message
import dev.fyro.dailycommit.resources.widget_choose_title
import dev.fyro.dailycommit.resources.widget_deleted_message
import dev.fyro.dailycommit.resources.widget_deleted_title
import dev.fyro.dailycommit.resources.widget_summary
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.load
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import dev.fyro.dailycommit.today.TodayHabitItem
import dev.fyro.dailycommit.today.buildTodayHabitItem
import dev.fyro.dailycommit.today.formatHabitSubtitle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.uuid.Uuid

/** What the button of a widget does. It is the same as the quick action on Today. */
enum class HabitWidgetAction {
    SAVE_ENTRY,

    /** Asks for an amount in the app. */
    LOG_AMOUNT,

    /** Opens the entry of today in the app, because the count is complete. */
    OPEN_TODAY,
}

/** What a widget on the home screen shows, with its text already in the language of the system. */
@Immutable
sealed interface HabitWidget {
    /** For screen readers, because the widget is a picture. */
    val description: String
}

@Immutable
data class ActiveHabitWidget(
    val item: TodayHabitItem,
    val today: LocalDate,
    override val description: String,
    val action: HabitWidgetAction,
    val actionDescription: String,
    internal val actionLabel: String,
    internal val progress: String,
    /** For a widget too narrow for [progress]. */
    internal val shortProgress: String?,
) : HabitWidget

@Immutable
data class ArchivedHabitWidget(
    val habitId: Uuid,
    override val description: String,
    internal val title: String,
    internal val message: String,
) : HabitWidget

/** The habit was deleted, or not chosen yet. */
@Immutable
data class WidgetWithoutHabit(
    override val description: String,
    internal val title: String,
    internal val message: String,
) : HabitWidget

/** The widget of [habit], which can be archived. */
suspend fun loadHabitWidget(
    habit: Habit,
    totals: DailyTotals,
    today: LocalDate,
    timeZone: TimeZone,
): HabitWidget {
    if (!habit.isActive) {
        val message = uiText(Res.string.widget_archived)
        return ArchivedHabitWidget(
            habitId = habit.id,
            description = uiText(Res.string.widget_summary, habit.name, message).load(),
            title = habit.name,
            message = message.load(),
        )
    }
    val item = buildTodayHabitItem(habit, totals, today, timeZone)
    val progress = formatWidgetProgress(item)
    val label = defaultActionLabel(habit.type, item.isActionDone)
    val actionDescription = defaultActionContentDescription(habit.type, null, item.isActionDone) ?: label
    return ActiveHabitWidget(
        item = item,
        today = today,
        description = uiText(Res.string.widget_summary, habit.name, progress).load(),
        action = item.widgetAction,
        actionDescription = actionDescription.load(),
        actionLabel = label.load(),
        progress = progress.load(),
        shortProgress = formatShortWidgetProgress(item)?.load(),
    )
}

/** @param wasDeleted false for a widget that never had a habit. */
suspend fun loadWidgetWithoutHabit(wasDeleted: Boolean): HabitWidget {
    val title = uiText(if (wasDeleted) Res.string.widget_deleted_title else Res.string.widget_choose_title)
    val message = uiText(if (wasDeleted) Res.string.widget_deleted_message else Res.string.widget_choose_message)
    return WidgetWithoutHabit(
        description = uiText(Res.string.widget_summary, title, message).load(),
        title = title.load(),
        message = message.load(),
    )
}

private val TodayHabitItem.widgetAction: HabitWidgetAction
    get() =
        when {
            quickActionSavesEntry || habit.type == HabitType.BOOLEAN -> HabitWidgetAction.SAVE_ENTRY
            habit.type == HabitType.MEASURABLE -> HabitWidgetAction.LOG_AMOUNT
            else -> HabitWidgetAction.OPEN_TODAY
        }

/** The line below the name: the week of a weekly goal, today's amount, the streak or the month. */
internal fun formatWidgetProgress(item: TodayHabitItem): UiText {
    val frequency = item.habit.frequency
    return if (frequency is HabitFrequency.Weekly) {
        uiText(Res.string.days_of_weekly_goal, item.completedThisWeek, frequency.times)
    } else {
        formatHabitSubtitle(item) ?: uiTextFor(item.completedThisMonth, Res.plurals.times_this_month)
    }
}

/** The same with fewer words, or null when it is already short. */
internal fun formatShortWidgetProgress(item: TodayHabitItem): UiText? {
    val habit = item.habit
    val frequency = habit.frequency
    val streak = item.streak
    return when {
        frequency is HabitFrequency.Weekly -> {
            uiText(Res.string.amount_of_goal, item.completedThisWeek, frequency.times)
        }

        habit.type != HabitType.BOOLEAN -> {
            if (habit.targetValue > Fixed.ZERO) {
                uiText(Res.string.amount_of_goal, item.todayTotal, habit.targetValue)
            } else {
                plainText(item.todayTotal.toString())
            }
        }

        streak != null && streak.current > 0 -> {
            formatStreakLength(streak.current, streak.unit)
        }

        frequency == HabitFrequency.None -> {
            uiTextFor(item.completedThisMonth, Res.plurals.times)
        }

        else -> {
            null
        }
    }
}
