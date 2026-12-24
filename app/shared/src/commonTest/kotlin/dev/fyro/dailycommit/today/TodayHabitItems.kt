package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** On Wednesday, December 23, with one entry on each of [days] in December. */
internal fun todayItem(
    habit: Habit,
    vararg days: Int,
): TodayHabitItem = todayItem(habit, days.asIterable())

internal fun todayItem(
    habit: Habit,
    days: Iterable<Int>,
): TodayHabitItem =
    buildTodayHabitItem(
        habit = habit,
        totals =
            habit.dailyTotals(
                days.map { HabitCompletion(habitId = habit.id, date = LocalDate(2026, 12, it), value = Fixed.ONE) },
            ),
        today = LocalDate(2026, 12, 23),
        timeZone = TimeZone.UTC,
    )
