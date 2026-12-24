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
        HabitColor.CORAL to HabitColorShades(dark = Color(0xFFFF9EA7), light = Color(0xFFC90139)),
        HabitColor.FLAME to HabitColorShades(dark = Color(0xFFFF9F88), light = Color(0xFFC12C03)),
        HabitColor.TANGERINE to HabitColorShades(dark = Color(0xFFFFA26D), light = Color(0xFFAD4602)),
        HabitColor.AMBER to HabitColorShades(dark = Color(0xFFFFCC58), light = Color(0xFF905B00)),
        HabitColor.GOLD to HabitColorShades(dark = Color(0xFFE4D645), light = Color(0xFF736804)),
        HabitColor.LIME to HabitColorShades(dark = Color(0xFFB1DD59), light = Color(0xFF576F01)),
        HabitColor.FOREST to HabitColorShades(dark = Color(0xFF7BDC72), light = Color(0xFF0C7701)),
        HabitColor.EMERALD to HabitColorShades(dark = Color(0xFF50DE97), light = Color(0xFF047549)),
        HabitColor.JADE to HabitColorShades(dark = Color(0xFF2EE0C5), light = Color(0xFF097464)),
        HabitColor.TEAL to HabitColorShades(dark = Color(0xFF44D7DE), light = Color(0xFF077179)),
        HabitColor.SKY to HabitColorShades(dark = Color(0xFF64D5FF), light = Color(0xFF056E95)),
        HabitColor.BLUE to HabitColorShades(dark = Color(0xFF76BFFF), light = Color(0xFF0065C5)),
        HabitColor.COBALT to HabitColorShades(dark = Color(0xFF94BAFF), light = Color(0xFF185BE5)),
        HabitColor.INDIGO to HabitColorShades(dark = Color(0xFFA9B5FF), light = Color(0xFF5051E7)),
        HabitColor.LAVENDER to HabitColorShades(dark = Color(0xFFC2AEFF), light = Color(0xFF7E41DB)),
        HabitColor.VIOLET to HabitColorShades(dark = Color(0xFFE0A1FF), light = Color(0xFF9F30BF)),
        HabitColor.FUCHSIA to HabitColorShades(dark = Color(0xFFF29FED), light = Color(0xFFAD26AB)),
        HabitColor.ORCHID to HabitColorShades(dark = Color(0xFFF49FD4), light = Color(0xFFBD1088)),
        HabitColor.ROSE to HabitColorShades(dark = Color(0xFFFF9DB4), light = Color(0xFFC5025A)),
        HabitColor.TERRACOTTA to HabitColorShades(dark = Color(0xFFEDAA8F), light = Color(0xFFA14E3A)),
        HabitColor.SAND to HabitColorShades(dark = Color(0xFFE6C28A), light = Color(0xFF7F623B)),
        HabitColor.SAGE to HabitColorShades(dark = Color(0xFFA5CDAA), light = Color(0xFF43714A)),
        HabitColor.SLATE to HabitColorShades(dark = Color(0xFFADBBCD), light = Color(0xFF56687F)),
        HabitColor.STONE to HabitColorShades(dark = Color(0xFFC5C0BA), light = Color(0xFF6B6661)),
    )

/**
 * Resolves a semantic [HabitColor] token to its UI accent color for dark or light mode.
 */
fun HabitColor.toAccentColor(darkTheme: Boolean = true): Color {
    val shades = HABIT_COLOR_PALETTE.getValue(this)
    return if (darkTheme) shades.dark else shades.light
}
