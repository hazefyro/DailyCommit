package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Semantic color tokens for habits.
 * The UI layer maps each token to theme-appropriate shades for dark and light modes.
 *
 * Existing enum names are stored in the database and backups and must not be renamed.
 */
@Serializable
enum class HabitColor(
    val displayName: String,
) {
    // Row 1: warm to green
    CORAL("Coral"),
    FLAME("Flame"),
    TANGERINE("Tangerine"),
    AMBER("Amber"),
    GOLD("Gold"),
    LIME("Lime"),
    FOREST("Forest"),
    EMERALD("Emerald"),

    // Row 2: aqua to violet
    JADE("Jade"),
    TEAL("Teal"),
    SKY("Sky"),
    BLUE("Blue"),
    COBALT("Cobalt"),
    INDIGO("Indigo"),
    LAVENDER("Lavender"),
    VIOLET("Violet"),

    // Row 3: magenta/rose and earthy/neutral
    FUCHSIA("Fuchsia"),
    ORCHID("Orchid"),
    ROSE("Rose"),
    TERRACOTTA("Terracotta"),
    SAND("Sand"),
    SAGE("Sage"),
    SLATE("Slate"),
    STONE("Stone"),
}

/** Picks a random color that no active habit uses, or any color when all are in use. */
fun List<Habit>.colorForNewHabit(random: Random = Random.Default): HabitColor {
    val used = filter { it.isActive }.map { it.color }.toSet()
    return (HabitColor.entries - used).ifEmpty { HabitColor.entries }.random(random)
}
