package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.model.asUpdateAfter
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Assigns a new display order to active habits in one step.
 *
 * Active habits listed in [orderedIds] come first in that order, followed by any remaining active
 * habits in their current order. Archived and soft-deleted habits keep their stored sort order,
 * and new sort orders skip slots held by archived habits so restoring one never collides.
 * Only habits whose [Habit.sortOrder] changes get an updated [Habit.updatedAt].
 */
fun List<Habit>.reorderHabits(
    orderedIds: List<Uuid>,
    at: Instant = Clock.System.now(),
): List<Habit> {
    require(orderedIds.distinct().size == orderedIds.size) { "Habit IDs must be unique." }
    val currentActive = activeHabits()
    if (currentActive.isEmpty()) return this

    val activeById = currentActive.associateBy(Habit::id)
    val requested = orderedIds.mapNotNull { activeById[it] }
    val requestedIds = requested.mapTo(mutableSetOf(), Habit::id)
    val newActiveOrder = requested + currentActive.filterNot { it.id in requestedIds }

    val reserved = filter { it.isArchived }.mapTo(mutableSetOf(), Habit::sortOrder)
    var nextOrder = 0
    val targetOrderById =
        buildMap(newActiveOrder.size) {
            for (habit in newActiveOrder) {
                while (nextOrder in reserved) {
                    nextOrder++
                }
                put(habit.id, nextOrder)
                nextOrder++
            }
        }

    return map { habit ->
        val targetOrder = targetOrderById[habit.id]
        if (targetOrder != null && habit.sortOrder != targetOrder) {
            habit.copy(sortOrder = targetOrder, updatedAt = at.asUpdateAfter(habit.updatedAt))
        } else {
            habit
        }
    }
}

/**
 * Appends a new completion for an active habit on the given date.
 */
fun List<HabitCompletion>.recordCompletion(
    habit: Habit,
    date: LocalDate,
    value: Fixed = Fixed.ONE,
    note: String? = null,
    at: Instant = Clock.System.now(),
): List<HabitCompletion> {
    require(habit.isActive) { "Cannot record a completion for an archived or deleted habit." }
    val normalizedValue = if (habit.type == HabitType.BOOLEAN) Fixed.ONE else value
    require(normalizedValue > Fixed.ZERO) { "HabitCompletion value must be greater than zero." }
    val currentDayTotal = habit.dailyTotals(this)[date] ?: Fixed.ZERO
    require(normalizedValue.raw <= Long.MAX_VALUE - currentDayTotal.raw) {
        "Daily total exceeds maximum supported value."
    }
    val normalizedNote = note?.trim()?.ifBlank { null }
    return this +
        HabitCompletion(
            habitId = habit.id,
            value = normalizedValue,
            date = date,
            note = normalizedNote,
            createdAt = at,
            updatedAt = at,
        )
}

/**
 * Adds one to a COUNT habit on the given date. Changes nothing when the daily target is already met.
 */
fun List<HabitCompletion>.addOneTowardGoal(
    habit: Habit,
    date: LocalDate,
    at: Instant = Clock.System.now(),
): List<HabitCompletion> {
    require(habit.type == HabitType.COUNT) { "addOneTowardGoal only supports COUNT habits." }
    require(habit.isActive) { "Cannot record a completion for an archived or deleted habit." }
    val total = habit.dailyTotals(this)[date] ?: Fixed.ZERO
    return if (habit.isCountGoalMet(total)) this else recordCompletion(habit = habit, date = date, at = at)
}

/**
 * Toggles completion state for a BOOLEAN habit on the given date.
 * If active entries exist for that date, soft-deletes them; otherwise marks the day as done.
 */
fun List<HabitCompletion>.toggleBooleanCompletion(
    habit: Habit,
    date: LocalDate,
    at: Instant = Clock.System.now(),
): List<HabitCompletion> {
    require(habit.type == HabitType.BOOLEAN) { "toggleBooleanCompletion only supports BOOLEAN habits." }
    return replaceDay(habit = habit, date = date, total = if (hasEntry(habit, date)) Fixed.ZERO else Fixed.ONE, at = at)
}

/**
 * Replaces all active entries on the given date with a single one, or with none when [total] is zero.
 * The replaced entries are soft-deleted.
 *
 * The result is kept under [dayCompletionId], also when the day was cleared: only then can another device see
 * that the day was cleared later than its own correction.
 */
fun List<HabitCompletion>.replaceDay(
    habit: Habit,
    date: LocalDate,
    total: Fixed,
    note: String? = null,
    at: Instant = Clock.System.now(),
): List<HabitCompletion> {
    require(habit.isActive) { "Cannot change the entries of an archived or deleted habit." }
    require(total >= Fixed.ZERO) { "The total of a day must not be negative." }
    val isCleared = total == Fixed.ZERO
    if (isCleared && !hasEntry(habit, date)) return this

    val id = dayCompletionId(habit.id, date)
    val (previous, others) = partition { it.id == id }
    return others.map { if (it.isEntryOf(habit, date)) it.softDelete(at) else it } +
        HabitCompletion(
            id = id,
            habitId = habit.id,
            value = if (isCleared || habit.type == HabitType.BOOLEAN) Fixed.ONE else total,
            date = date,
            note = note?.trim()?.ifBlank { null }.takeUnless { isCleared },
            createdAt = at,
            updatedAt = previous.firstOrNull()?.let { at.asUpdateAfter(it.updatedAt) } ?: at,
            deletedAt = at.takeIf { isCleared },
        )
}

/**
 * Soft-deletes the most recent active completion for a habit on the given date.
 */
fun List<HabitCompletion>.undoLatestCompletion(
    habit: Habit,
    date: LocalDate,
    at: Instant = Clock.System.now(),
): List<HabitCompletion> {
    require(habit.isActive) { "Cannot undo a completion for an archived or deleted habit." }
    val targetIndex =
        withIndex()
            .filter { it.value.isEntryOf(habit, date) }
            .maxWithOrNull(compareBy<IndexedValue<HabitCompletion>> { it.value.createdAt }.thenBy { it.index })
            ?.index
            ?: return this

    return mapIndexed { index, completion ->
        if (index == targetIndex) {
            completion.softDelete(at)
        } else {
            completion
        }
    }
}

private fun List<HabitCompletion>.hasEntry(
    habit: Habit,
    date: LocalDate,
): Boolean = any { it.isEntryOf(habit, date) }

private fun HabitCompletion.isEntryOf(
    habit: Habit,
    date: LocalDate,
): Boolean = habitId == habit.id && this.date == date && deletedAt == null

private fun HabitCompletion.softDelete(at: Instant): HabitCompletion =
    copy(deletedAt = at, updatedAt = at.asUpdateAfter(updatedAt))
