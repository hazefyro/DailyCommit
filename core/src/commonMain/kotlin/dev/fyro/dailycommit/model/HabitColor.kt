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
enum class HabitColor {
    // Row 1: warm to green
    CORAL,
    FLAME,
    TANGERINE,
    AMBER,
    GOLD,
    LIME,
    FOREST,
    EMERALD,

    // Row 2: aqua to violet
    JADE,
    TEAL,
    SKY,
    BLUE,
    COBALT,
    INDIGO,
    LAVENDER,
    VIOLET,

    // Row 3: magenta/rose and earthy/neutral
    FUCHSIA,
    ORCHID,
    ROSE,
    TERRACOTTA,
    SAND,
    SAGE,
    SLATE,
    STONE,
}

/** Picks a random color that no active habit uses, or any color when all are in use. */
fun List<Habit>.colorForNewHabit(random: Random = Random.Default): HabitColor {
    val used = filter { it.isActive }.map { it.color }.toSet()
    return (HabitColor.entries - used).ifEmpty { HabitColor.entries }.random(random)
}
