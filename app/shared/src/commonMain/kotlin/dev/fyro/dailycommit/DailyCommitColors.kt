package dev.fyro.dailycommit

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Keep the roles paired with docs/design/tokens.json in both themes.
private val trueBlack =
    darkColorScheme(
        primary = Color(0xFFFAFAFB),
        onPrimary = Color(0xFF101012),
        surface = Color.Black,
        onSurface = Color(0xFFFAFAFB),
        surfaceContainer = Color(0xFF111113),
        surfaceContainerHigh = Color(0xFF1C1C1F),
        surfaceContainerHighest = Color(0xFF1C1C1F),
        surfaceVariant = Color(0xFF29292E),
        onSurfaceVariant = Color(0xFFBFC0CA),
        outline = Color(0xFF777881),
        outlineVariant = Color(0xFF28282C),
    )

private val white =
    lightColorScheme(
        primary = Color(0xFF141417),
        onPrimary = Color.White,
        surface = Color.White,
        onSurface = Color(0xFF141417),
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF5F5F7),
        surfaceContainerHighest = Color(0xFFF5F5F7),
        surfaceVariant = Color(0xFFE8EAEE),
        onSurfaceVariant = Color(0xFF484A54),
        outline = Color(0xFF81838C),
        outlineVariant = Color(0xFFE1E2E6),
    )

internal fun dailyCommitColors(darkTheme: Boolean) = if (darkTheme) trueBlack else white
