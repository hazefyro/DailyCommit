package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class Habit(
    val id: Uuid = Uuid.generateV7(),
    val name: String,
    val type: HabitType = HabitType.BOOLEAN,
    val targetValue: Double = 1.0,
    val unit: String? = null,
    val description: String? = null,
    val colorHex: String,
    val createdAt: Instant = Clock.System.now(),
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "HabitName must not be blank" }
        require(targetValue.isFinite() && targetValue >= 0.0) {
            "HabitTargetValue must be a finite number greater than or equal to zero."
        }
        require(unit?.isNotBlank() ?: true) { "HabitUnit must not be blank." }
        require(description?.isNotBlank() ?: true) { "HabitDescription must not be blank." }
        require(HEX_COLOR_REGEX.matches(colorHex))
        { "HabitColorHex must be a valid hex color (e.g. #2EA043): $colorHex." }
    }

    companion object {
        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    }
}
