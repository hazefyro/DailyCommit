package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.Color
import dev.fyro.dailycommit.model.HabitColor

internal const val HABIT_BADGE_ALPHA = 0.10f

private data class HabitColorShades(
    val dark: Color,
    val light: Color,
)

private val HABIT_COLOR_PALETTE: Map<HabitColor, HabitColorShades> =
    mapOf(
        HabitColor.CORAL to HabitColorShades(dark = Color(0xFFFF9EA7), light = Color(0xFF881E2D)),
        HabitColor.FLAME to HabitColorShades(dark = Color(0xFFFF9F88), light = Color(0xFF86220B)),
        HabitColor.TANGERINE to HabitColorShades(dark = Color(0xFFFFA26D), light = Color(0xFF7A3106)),
        HabitColor.AMBER to HabitColorShades(dark = Color(0xFFFFCC58), light = Color(0xFF644100)),
        HabitColor.GOLD to HabitColorShades(dark = Color(0xFFE4D645), light = Color(0xFF504800)),
        HabitColor.LIME to HabitColorShades(dark = Color(0xFFB1DD59), light = Color(0xFF3C4E01)),
        HabitColor.FOREST to HabitColorShades(dark = Color(0xFF7BDC72), light = Color(0xFF1A5315)),
        HabitColor.EMERALD to HabitColorShades(dark = Color(0xFF50DE97), light = Color(0xFF005332)),
        HabitColor.JADE to HabitColorShades(dark = Color(0xFF2EE0C5), light = Color(0xFF005246)),
        HabitColor.TEAL to HabitColorShades(dark = Color(0xFF44D7DE), light = Color(0xFF005056)),
        HabitColor.SKY to HabitColorShades(dark = Color(0xFF64D5FF), light = Color(0xFF004D6A)),
        HabitColor.BLUE to HabitColorShades(dark = Color(0xFF76BFFF), light = Color(0xFF05478C)),
        HabitColor.COBALT to HabitColorShades(dark = Color(0xFF94BAFF), light = Color(0xFF16419A)),
        HabitColor.INDIGO to HabitColorShades(dark = Color(0xFFA9B5FF), light = Color(0xFF383C9D)),
        HabitColor.LAVENDER to HabitColorShades(dark = Color(0xFFC2AEFF), light = Color(0xFF573295)),
        HabitColor.VIOLET to HabitColorShades(dark = Color(0xFFE0A1FF), light = Color(0xFF692E7C)),
        HabitColor.FUCHSIA to HabitColorShades(dark = Color(0xFFF29FED), light = Color(0xFF771C76)),
        HabitColor.ORCHID to HabitColorShades(dark = Color(0xFFF49FD4), light = Color(0xFF801D5D)),
        HabitColor.ROSE to HabitColorShades(dark = Color(0xFFFF9DB4), light = Color(0xFF881941)),
        HabitColor.TERRACOTTA to HabitColorShades(dark = Color(0xFFEDAA8F), light = Color(0xFF753525)),
        HabitColor.SAND to HabitColorShades(dark = Color(0xFFE6C28A), light = Color(0xFF5D4322)),
        HabitColor.SAGE to HabitColorShades(dark = Color(0xFFA5CDAA), light = Color(0xFF2E4E33)),
        HabitColor.SLATE to HabitColorShades(dark = Color(0xFFADBBCD), light = Color(0xFF3D4958)),
        HabitColor.STONE to HabitColorShades(dark = Color(0xFFC5C0BA), light = Color(0xFF4B4742)),
    )

/**
 * Resolves a semantic [HabitColor] token to its UI accent color for dark or light mode.
 */
fun HabitColor.toAccentColor(darkTheme: Boolean = true): Color {
    val shades = HABIT_COLOR_PALETTE.getValue(this)
    return if (darkTheme) shades.dark else shades.light
}
