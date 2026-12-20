package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable

@Serializable
enum class HabitType {
    BOOLEAN,
    COUNT,
    MEASURABLE,
}
