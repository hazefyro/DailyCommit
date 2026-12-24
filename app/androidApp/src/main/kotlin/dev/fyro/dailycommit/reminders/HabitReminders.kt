package dev.fyro.dailycommit.reminders

import android.content.Context
import dev.fyro.dailycommit.domain.dueReminders
import dev.fyro.dailycommit.domain.needsReminder
import dev.fyro.dailycommit.domain.nextReminders
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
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
    suspend fun followChanges() {
        combine(repository.observeHabits(), repository.observeCompletions(), ::Pair)
            .conflate()
            .collect { [habits, completions] -> update(habits, completions) }
    }

    /** Shows the reminders that are due and sets the alarm for the next one. */
    suspend fun update() = update(repository.observeHabits().first(), repository.observeCompletions().first())

    private suspend fun update(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
    ) = mutex.withLock {
        val now = Clock.System.now()
        val timeZone = TimeZoneContext.System.currentTimeZone()
        val today = now.toLocalDateTime(timeZone).date

        notifications.cancelAllExcept(habits.filter { it.needsReminder(completions, today) })
        habits
            .dueReminders(plan.read(), completions, now, timeZone)
            .forEach { habit -> notifications.show(habit, formatReminderText(habit, completions, today)) }

        val next = habits.nextReminders(now, timeZone)
        plan.write(next)
        alarms.setFor(next.values.minOrNull())
    }
}
