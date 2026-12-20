package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.Color

val HABIT_COLOR_PRESETS =
    listOf(
        "#2EA043",
        "#1F6FEB",
        "#8957E5",
        "#DB6D28",
        "#DA3633",
        "#D29922",
        "#219EBC",
        "#BF4B8A",
    )

fun parseHexColor(colorHex: String): Color {
    val rgb = colorHex.removePrefix("#").toLong(16)
    return Color(0xFF000000L or rgb)
}
