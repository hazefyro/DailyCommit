package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.sumOfFixed
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Habits and entries together, including archived and soft-deleted ones. */
data class HabitData(
    val habits: List<Habit> = emptyList(),
    val completions: List<HabitCompletion> = emptyList(),
)

/** How many records an import adds and changes. */
data class ImportSummary(
    val addedHabits: Int = 0,
    val changedHabits: Int = 0,
    val addedEntries: Int = 0,
    val changedEntries: Int = 0,
) {
    val isEmpty: Boolean
        get() = this == ImportSummary()
}

/**
 * The records of [incoming] to save: those that are missing here, and those with a later update.
 *
 * @throws ArithmeticException when they would make the total of a day too large to show.
 */
fun HabitData.changesFrom(incoming: HabitData): HabitData {
    val changes =
        HabitData(
            habits = incoming.habits.newerThan(habits, Habit::id, Habit::updatedAt),
            completions = incoming.completions.newerThan(completions, HabitCompletion::id, HabitCompletion::updatedAt),
        )
    applying(changes)
        .completions
        .filter { it.deletedAt == null }
        .groupBy { it.habitId to it.date }
        .values
        .forEach { entries -> entries.sumOfFixed(HabitCompletion::value) }
    return changes
}

/** This data after [changes] were saved. */
internal fun HabitData.applying(changes: HabitData): HabitData =
    HabitData(
        habits = (habits + changes.habits).associateBy(Habit::id).values.toList(),
        completions = (completions + changes.completions).associateBy(HabitCompletion::id).values.toList(),
    )

/** Counts [changes] made to this data. New records are left out when they or their habit are deleted. */
fun HabitData.summaryOf(changes: HabitData): ImportSummary {
    val habitIds = habits.map(Habit::id).toSet()
    val entryIds = completions.map(HabitCompletion::id).toSet()
    val deletedHabitIds =
        applying(changes)
            .habits
            .filter { it.isDeleted }
            .map(Habit::id)
            .toSet()
    val (changedHabits, newHabits) = changes.habits.partition { it.id in habitIds }
    val (changedEntries, newEntries) = changes.completions.partition { it.id in entryIds }
    return ImportSummary(
        addedHabits = newHabits.count { !it.isDeleted },
        changedHabits = changedHabits.size,
        addedEntries = newEntries.count { it.deletedAt == null && it.habitId !in deletedHabitIds },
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
