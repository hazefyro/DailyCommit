package dev.fyro.dailycommit.reminders

import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.amount_today
import dev.fyro.dailycommit.resources.days_of_weekly_goal
import dev.fyro.dailycommit.resources.reminder_not_done
import dev.fyro.dailycommit.resources.time_am
import dev.fyro.dailycommit.resources.time_pm
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.load
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.today.formatTodayAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val HOURS_ON_DIAL = 12

/** The progress to show below the name of a habit in its reminder, in the language of the system. */
suspend fun loadReminderText(
    habit: Habit,
    totals: DailyTotals,
    today: LocalDate,
): String = formatReminderText(habit, totals, today).load()

internal fun formatReminderText(
    habit: Habit,
    totals: DailyTotals,
    today: LocalDate,
): UiText {
    val frequency = habit.frequency
    val amount = if (habit.targetValue > Fixed.ZERO) formatTodayAmount(habit, totals[today] ?: Fixed.ZERO) else null
    return when {
        frequency is HabitFrequency.Weekly -> {
            uiText(Res.string.days_of_weekly_goal, habit.completedDaysInWeek(today, totals), frequency.times)
        }

        amount != null -> {
            uiText(Res.string.amount_today, amount)
        }

        else -> {
            uiText(Res.string.reminder_not_done)
        }
    }
}

internal fun formatReminderTime(
    time: LocalTime,
    is24Hour: Boolean,
): UiText {
    val minute = time.minute.toString().padStart(2, '0')
    if (is24Hour) return plainText("${time.hour.toString().padStart(2, '0')}:$minute")
    val hour = if (time.hour % HOURS_ON_DIAL == 0) HOURS_ON_DIAL else time.hour % HOURS_ON_DIAL
    return uiText(if (time.hour < HOURS_ON_DIAL) Res.string.time_am else Res.string.time_pm, "$hour:$minute")
}
