package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Habits and entries together, including archived and soft-deleted ones. */
data class HabitData(
    val habits: List<Habit> = emptyList(),
    val completions: List<HabitCompletion> = emptyList(),
)

/** What an import does to the data that is visible in the app. */
data class ImportSummary(
    val addedHabits: Int = 0,
    val changedHabits: Int = 0,
    val addedEntries: Int = 0,
    val changedEntries: Int = 0,
) {
    val isEmpty: Boolean
        get() = this == ImportSummary()
}

/** The records of [incoming] to save: those that are missing here, and those with a later update. */
fun HabitData.changesFrom(incoming: HabitData): HabitData =
    HabitData(
        habits = incoming.habits.newerThan(habits, Habit::id, Habit::updatedAt),
        completions = incoming.completions.newerThan(completions, HabitCompletion::id, HabitCompletion::updatedAt),
    )

/** Counts [changes] made to this data. A new record that is already deleted does not count as added. */
fun HabitData.summaryOf(changes: HabitData): ImportSummary {
    val habitIds = habits.map(Habit::id).toSet()
    val entryIds = completions.map(HabitCompletion::id).toSet()
    val (changedHabits, newHabits) = changes.habits.partition { it.id in habitIds }
    val (changedEntries, newEntries) = changes.completions.partition { it.id in entryIds }
    return ImportSummary(
        addedHabits = newHabits.count { !it.isDeleted },
        changedHabits = changedHabits.size,
        addedEntries = newEntries.count { it.deletedAt == null },
        changedEntries = changedEntries.size,
    )
}

private fun <T> List<T>.newerThan(
    current: List<T>,
    id: (T) -> Uuid,
    updatedAt: (T) -> Instant,
): List<T> {
    val currentById = current.associateBy(id)
    return filter { record ->
        val existing = currentById[id(record)]
        existing == null || updatedAt(record) > updatedAt(existing)
    }
}
