package dev.fyro.dailycommit.reminders

import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.today.formatTodayAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val HOURS_ON_DIAL = 12

/** The progress to show below the name of a habit in its reminder. */
fun formatReminderText(
    habit: Habit,
    completions: List<HabitCompletion>,
    today: LocalDate,
): String {
    val frequency = habit.frequency
    return when {
        frequency is HabitFrequency.Weekly -> {
            "${habit.completedDaysInWeek(today, completions)} / ${frequency.times} this week"
        }

        habit.type == HabitType.BOOLEAN || habit.targetValue <= Fixed.ZERO -> {
            "Not done yet today"
        }

        else -> {
            "${formatTodayAmount(habit, habit.dailyTotals(completions)[today] ?: Fixed.ZERO)} today"
        }
    }
}

internal fun formatReminderTime(
    time: LocalTime,
    is24Hour: Boolean,
): String {
    val minute = time.minute.toString().padStart(2, '0')
    if (is24Hour) return "${time.hour.toString().padStart(2, '0')}:$minute"
    val hour = if (time.hour % HOURS_ON_DIAL == 0) HOURS_ON_DIAL else time.hour % HOURS_ON_DIAL
    return "$hour:$minute ${if (time.hour < HOURS_ON_DIAL) "AM" else "PM"}"
}
