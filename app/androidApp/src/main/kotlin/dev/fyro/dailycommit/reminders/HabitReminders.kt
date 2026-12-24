package dev.fyro.dailycommit.reminders

import android.content.Context
import dev.fyro.dailycommit.domain.dueReminders
import dev.fyro.dailycommit.domain.needsReminder
import dev.fyro.dailycommit.domain.nextReminders
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.ReminderProgress
import dev.fyro.dailycommit.repository.getReminderProgress
import dev.fyro.dailycommit.repository.observeReminderProgress
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Shows the reminders of habits and keeps the alarm for the next one.
 *
 * Everything is worked out again from the habits on every alarm and every change, so it does not matter how often
 * or how late that happens.
 */
class HabitReminders(
    context: Context,
    private val repository: HabitRepository,
) {
    private val alarms = ReminderAlarms(context)
    private val plan = ReminderPlan(context)
    private val notifications = ReminderNotifications(context)
    private val mutex = Mutex()

    /** Whether the system would show a reminder now. */
    val areAllowed: Boolean
        get() = notifications.areAllowed

    /** Updates the reminders after every change, for as long as the app runs. */
    suspend fun followChanges() = repository.observeReminderProgress().conflate().collect(::update)

    /** Shows the reminders that are due and sets the alarm for the next one. */
    suspend fun update() = update(repository.getReminderProgress())

    private suspend fun update(progress: ReminderProgress) =
        mutex.withLock {
            val habits = progress.habits
            val totalsByHabit = progress.totalsByHabit
            val now = Clock.System.now()
            val timeZone = TimeZoneContext.System.currentTimeZone()
            val today = now.toLocalDateTime(timeZone).date

            notifications.cancelAllExcept(habits.filter { it.needsReminder(totalsByHabit[it.id].orEmpty(), today) })
            habits
                .dueReminders(plan.read(), totalsByHabit, now, timeZone)
                .forEach { habit ->
                    val totals = totalsByHabit[habit.id].orEmpty()
                    notifications.show(habit, formatReminderText(habit, totals, today))
                }

            val next = habits.nextReminders(now, timeZone)
            plan.write(next)
            alarms.setFor(next.values.minOrNull())
        }
}
