package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.Color
import dev.fyro.dailycommit.model.HabitColor

private data class HabitColorShades(
    val dark: Color,
    val light: Color,
)

private val HABIT_COLOR_PALETTE: Map<HabitColor, HabitColorShades> =
    mapOf(
        HabitColor.CORAL to HabitColorShades(dark = Color(0xFFFF6B7A), light = Color(0xFFE11D48)),
        HabitColor.TANGERINE to HabitColorShades(dark = Color(0xFFFF9F5A), light = Color(0xFFC2410C)),
        HabitColor.AMBER to HabitColorShades(dark = Color(0xFFFACC48), light = Color(0xFFD97706)),
        HabitColor.LIME to HabitColorShades(dark = Color(0xFFA3E645), light = Color(0xFF65A30D)),
        HabitColor.EMERALD to HabitColorShades(dark = Color(0xFF4ADE80), light = Color(0xFF15803D)),
        HabitColor.TEAL to HabitColorShades(dark = Color(0xFF45D9C8), light = Color(0xFF0F766E)),
        HabitColor.SKY to HabitColorShades(dark = Color(0xFF67D5F5), light = Color(0xFF0284C7)),
        HabitColor.BLUE to HabitColorShades(dark = Color(0xFF6CA8FF), light = Color(0xFF1D4ED8)),
        HabitColor.TERRACOTTA to HabitColorShades(dark = Color(0xFFE59A73), light = Color(0xFFB45309)),
        HabitColor.SAND to HabitColorShades(dark = Color(0xFFE3C587), light = Color(0xFFA16207)),
        HabitColor.ROSE to HabitColorShades(dark = Color(0xFFF687B3), light = Color(0xFFDB2777)),
        HabitColor.ORCHID to HabitColorShades(dark = Color(0xFFEA8FD8), light = Color(0xFFC026D3)),
        HabitColor.VIOLET to HabitColorShades(dark = Color(0xFFD08CFF), light = Color(0xFF7C3AED)),
        HabitColor.LAVENDER to HabitColorShades(dark = Color(0xFFB59CFF), light = Color(0xFF6D28D9)),
        HabitColor.INDIGO to HabitColorShades(dark = Color(0xFF8FA2FF), light = Color(0xFF4338CA)),
        HabitColor.SLATE to HabitColorShades(dark = Color(0xFFB4C0CE), light = Color(0xFF475569)),
    )

/**
 * Resolves a semantic [HabitColor] token to its UI accent color for dark or light mode.
 */
fun HabitColor.toAccentColor(darkTheme: Boolean = true): Color {
    val shades = HABIT_COLOR_PALETTE.getValue(this)
    return if (darkTheme) shades.dark else shades.light
}
