package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class Habit(
    @Required
    val id: Uuid = Uuid.generateV7(),
    val name: String,
    val type: HabitType = HabitType.BOOLEAN,
    @SerialName("targetRaw")
    val targetValue: Fixed = Fixed.ONE,
    val unit: String? = null,
    val frequency: HabitFrequency = HabitFrequency.Daily,
    val description: String? = null,
    val icon: HabitIcon = HabitIcon.TERMINAL,
    val color: HabitColor = HabitColor.EMERALD,
    /** When to remind about the habit, in the time zone of the device. Null for no reminder. */
    val reminderTime: LocalTime? = null,
    val sortOrder: Int = 0,
    @Required
    val createdAt: Instant = Clock.System.now(),
    @Required
    val updatedAt: Instant = createdAt,
    val archivedAt: Instant? = null,
    val deletedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "HabitName must not be blank." }
        require(targetValue >= Fixed.ZERO) {
            "HabitTargetValue must be greater than or equal to zero."
        }
        require(unit?.isNotBlank() ?: true) { "HabitUnit must not be blank." }
        require(description?.isNotBlank() ?: true) { "HabitDescription must not be blank." }
        require(sortOrder >= 0) { "HabitSortOrder must be greater than or equal to zero." }
    }

    val isDeleted: Boolean
        get() = deletedAt != null

    val isArchived: Boolean
        get() = archivedAt != null && deletedAt == null

    val isActive: Boolean
        get() = archivedAt == null && deletedAt == null

    fun archive(at: Instant = Clock.System.now()): Habit {
        if (isDeleted || isArchived) return this
        return copy(archivedAt = at, updatedAt = at.asUpdateAfter(updatedAt))
    }

    fun unarchive(at: Instant = Clock.System.now()): Habit {
        if (isDeleted || !isArchived) return this
        return copy(archivedAt = null, updatedAt = at.asUpdateAfter(updatedAt))
    }

    fun delete(at: Instant = Clock.System.now()): Habit {
        if (isDeleted) return this
        return copy(deletedAt = at, updatedAt = at.asUpdateAfter(updatedAt))
    }

    /** Entries keep their amounts when the type or the target changes, so past days follow the new goal. */
    fun edit(
        name: String = this.name,
        description: String? = this.description,
        type: HabitType = this.type,
        targetValue: Fixed = this.targetValue,
        unit: String? = this.unit,
        frequency: HabitFrequency = this.frequency,
        icon: HabitIcon = this.icon,
        color: HabitColor = this.color,
        reminderTime: LocalTime? = this.reminderTime,
        sortOrder: Int = this.sortOrder,
        at: Instant = Clock.System.now(),
    ): Habit {
        require(!isDeleted) { "Cannot edit a deleted habit." }
        val normalizedTarget = if (type == HabitType.BOOLEAN) Fixed.ONE else targetValue
        val normalizedUnit = if (type == HabitType.BOOLEAN) null else unit?.trim()?.ifBlank { null }
        return copy(
            name = name.trim(),
            description = description?.trim()?.ifBlank { null },
            type = type,
            targetValue = normalizedTarget,
            unit = normalizedUnit,
            frequency = frequency,
            icon = icon,
            color = color,
            reminderTime = reminderTime,
            sortOrder = sortOrder,
            updatedAt = at.asUpdateAfter(updatedAt),
        )
    }

    /**
     * The version to store when this one is saved over [stored]. A deleted habit stays deleted, and the result is
     * always later than [stored], which may have changed since this version was read.
     */
    fun replacing(stored: Habit?): Habit =
        when {
            stored == null -> this
            stored.isDeleted || stored == this -> stored
            else -> copy(updatedAt = updatedAt.asUpdateAfter(stored.updatedAt))
        }
}

fun List<Habit>.activeHabits(): List<Habit> =
    filter { it.isActive }
        .sortedWith(compareBy<Habit> { it.sortOrder }.thenBy { it.createdAt })

fun List<Habit>.archivedHabits(): List<Habit> =
    filter { it.isArchived }
        .sortedWith(compareByDescending<Habit> { it.archivedAt }.thenBy { it.createdAt })
