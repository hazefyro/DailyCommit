package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class HabitCompletion(
    val id: Uuid = Uuid.generateV7(),
    val habitId: Uuid,
    val value: Double = 1.0,
    val date: LocalDate,
    val note: String? = null,
    val createdAt: Instant = Clock.System.now(),
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
) {
    init {
        require(value.isFinite() && value > 0.0) {
            "HabitCompletion value must be a finite number greater than zero."
        }
        require(note?.isNotBlank() ?: true) { "HabitCompletion note must not be blank." }
    }
}
