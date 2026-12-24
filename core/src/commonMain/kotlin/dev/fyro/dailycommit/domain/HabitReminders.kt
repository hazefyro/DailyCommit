package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler.Companion.USE_OFFSET_BEFORE
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Whether there is still something to remind about on [date]. The goal of the day, or of its week for a weekly
 * habit, must not be met yet. Without a goal, any entry of the day is enough to stay quiet.
 */
fun Habit.needsReminder(
    totals: DailyTotals,
    date: LocalDate,
): Boolean {
    if (!hasActiveReminder) return false
    val total = totals[date]
    return when (frequency) {
        HabitFrequency.Daily -> total == null || !isGoalMet(total)
        is HabitFrequency.Weekly -> (total == null || !isGoalMet(total)) && !isWeeklyGoalMet(date, totals)
        HabitFrequency.None -> total == null
    }
}

/** Whether the habit can remind at all, now or later. */
val Habit.hasActiveReminder: Boolean
    get() = isActive && reminderTime != null

/**
 * The next reminder of each habit that has one, always later than [now]. Goals are not checked yet, because they
 * can still change before that time.
 */
fun List<Habit>.nextReminders(
    now: Instant,
    timeZone: TimeZone,
): Map<Uuid, Instant> =
    buildMap {
        for (habit in this@nextReminders) {
            habit.nextReminderAfter(now, timeZone)?.let { put(habit.id, it) }
        }
    }

/**
 * Habits to remind about at [now].
 *
 * A reminder is due when its time in [planned], an earlier result of [nextReminders], has passed and is still
 * the right time for today. A reminder that is late, because the phone was off, therefore comes only on the
 * same day, and one that was moved or added in the meantime waits for its next time.
 */
fun List<Habit>.dueReminders(
    planned: Map<Uuid, Instant>,
    totalsByHabit: Map<Uuid, DailyTotals>,
    now: Instant,
    timeZone: TimeZone,
): List<Habit> {
    val today = now.toLocalDateTime(timeZone).date
    return filter { habit ->
        val plannedAt = planned[habit.id]
        plannedAt != null &&
            plannedAt <= now &&
            plannedAt == habit.reminderOn(today, timeZone) &&
            habit.needsReminder(totalsByHabit[habit.id].orEmpty(), today)
    }
}

private fun Habit.nextReminderAfter(
    now: Instant,
    timeZone: TimeZone,
): Instant? {
    if (!isActive) return null
    val today = now.toLocalDateTime(timeZone).date
    return reminderOn(today, timeZone)?.takeIf { it > now }
        ?: reminderOn(today.plus(1, DateTimeUnit.DAY), timeZone)
}

/** A time skipped by daylight saving moves forward by the length of the gap. */
private fun Habit.reminderOn(
    date: LocalDate,
    timeZone: TimeZone,
): Instant? = reminderTime?.let { time -> date.atTime(time).toInstant(timeZone, USE_OFFSET_BEFORE) }
