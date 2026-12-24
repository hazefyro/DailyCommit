package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.hasActiveReminder
import dev.fyro.dailycommit.model.Habit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.uuid.Uuid

/** Everything that decides which reminders to show. */
data class ReminderProgress(
    val habits: List<Habit>,
    /** Empty while no habit has a reminder. */
    val totalsByHabit: Map<Uuid, DailyTotals>,
)

/** Reads the current state, while the first value of [observeReminderProgress] can be from before the latest change. */
suspend fun HabitRepository.getReminderProgress(): ReminderProgress {
    val habits = getHabits()
    val needsHistory = habits.any { it.hasActiveReminder }
    return ReminderProgress(habits, if (needsHistory) getDailyTotals() else emptyMap())
}

/** Reads no history while no habit has a reminder, because then nothing depends on it. */
@OptIn(ExperimentalCoroutinesApi::class)
fun HabitRepository.observeReminderProgress(): Flow<ReminderProgress> =
    observeHabits()
        .map { habits -> habits.any { it.hasActiveReminder } }
        .distinctUntilChanged()
        .flatMapLatest { needsHistory ->
            if (needsHistory) {
                combine(observeHabits(), observeDailyTotals(), ::ReminderProgress)
            } else {
                observeHabits()
                    // A habit that just got a reminder waits for its history.
                    .filter { habits -> habits.none { it.hasActiveReminder } }
                    .map { habits -> ReminderProgress(habits, emptyMap()) }
            }
        }
