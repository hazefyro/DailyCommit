package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable

/**
 * Semantic color tokens for habits.
 * The UI layer maps each token to theme-appropriate shades for dark and light modes.
 */
@Serializable
enum class HabitColor(
    val displayName: String,
) {
    CORAL("Coral"),
    TANGERINE("Tangerine"),
    AMBER("Amber"),
    LIME("Lime"),
    EMERALD("Emerald"),
    TEAL("Teal"),
    SKY("Sky"),
    BLUE("Blue"),
    TERRACOTTA("Terracotta"),
    SAND("Sand"),
    ROSE("Rose"),
    ORCHID("Orchid"),
    VIOLET("Violet"),
    LAVENDER("Lavender"),
    INDIGO("Indigo"),
    SLATE("Slate"),
}
