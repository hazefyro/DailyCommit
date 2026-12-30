package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.sumOfFixed
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

/** Habits and entries together, including archived and soft-deleted ones. */
@Serializable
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

// The content decides only between different records with the same update time. Which one wins does not matter,
// as long as every device picks the same one.
private val habitVersions = compareBy<Habit>({ it.isDeleted }, { it.updatedAt }, { Json.encodeToString(it) })
private val completionVersions = compareBy<HabitCompletion>({ it.updatedAt }, { Json.encodeToString(it) })

/**
 * The records of [incoming] to save: those that are missing here, and those that win over the version here.
 * The later update wins, but a deleted habit always wins over one that is not deleted. Devices that merge each
 * other's data therefore end up with the same records, in whatever order they do it.
 *
 * @throws ArithmeticException when they would make the total of a day too large to show.
 */
fun HabitData.changesFrom(incoming: HabitData): HabitData {
    val changes =
        HabitData(
            habits = incoming.habits.winningOver(habits, Habit::id, habitVersions),
            completions = incoming.completions.winningOver(completions, HabitCompletion::id, completionVersions),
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

private fun <T> List<T>.winningOver(
    current: List<T>,
    id: (T) -> Uuid,
    versions: Comparator<T>,
): List<T> {
    val currentById = current.associateBy(id)
    return filter { record ->
        val existing = currentById[id(record)]
        existing == null || (record != existing && versions.compare(record, existing) > 0)
    }
}
