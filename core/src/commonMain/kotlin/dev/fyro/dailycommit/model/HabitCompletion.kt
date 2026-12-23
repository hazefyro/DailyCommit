package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class HabitCompletion(
    @Required
    val id: Uuid = Uuid.generateV7(),
    val habitId: Uuid,
    @SerialName("valueRaw")
    val value: Fixed = Fixed.ONE,
    val date: LocalDate,
    val note: String? = null,
    @Required
    val createdAt: Instant = Clock.System.now(),
    @Required
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
) {
    init {
        require(value > Fixed.ZERO) { "HabitCompletion value must be greater than zero." }
        require(note?.isNotBlank() ?: true) { "HabitCompletion note must not be blank." }
    }
}
