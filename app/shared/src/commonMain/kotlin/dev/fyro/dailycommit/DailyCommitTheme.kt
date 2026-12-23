package dev.fyro.dailycommit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared layout, radius, icon, and opacity tokens mirrored from docs/design/tokens.json.
 */
object DailyCommitTokens {
    object Layout {
        val pageInset = 16.dp
        val contentMaxWidth = 1064.dp
        val cardPadding = 16.dp
        val cardPaddingWide = 24.dp
        val rowGap = 10.dp
        val rowGapWide = 12.dp
        val cardGap = 16.dp
        val cardGapWide = 20.dp
        val controlHeight = 44.dp
        val primaryActionHeight = 48.dp
        val borderWidth = 1.dp
    }

    object Radius {
        val control = 12.dp
        val headerAction = 14.dp
        val menu = 18.dp
        val card = 17.dp
        val cardWide = 20.dp
        val dialog = 24.dp
        val sheet = 26.dp
    }

    object IconSize {
        val action = 18.dp
        val headerAction = 22.dp
        val habit = 22.dp
    }

    /** Starting sizes. The grid stretches its cells to fill the card. */
    data class ContributionGrid(
        val cell: Dp,
        val gap: Dp,
        val radius: Dp,
    ) {
        companion object {
            val phone = ContributionGrid(cell = 11.dp, gap = 2.7.dp, radius = 2.5.dp)
            val wide = ContributionGrid(cell = 13.dp, gap = 2.5.dp, radius = 3.dp)
        }
    }

    object Opacity {
        const val BADGE_TINT = 0.10f
        const val PARTIAL_DAY_TINT = 0.10f
    }
}

internal val LocalDailyCommitDarkTheme = staticCompositionLocalOf { true }
internal val LocalDailyCommitWideLayout = staticCompositionLocalOf { false }

object DailyCommitTheme {
    val typography: DailyCommitTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalDailyCommitTypography.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalDailyCommitDarkTheme.current

    val isWide: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalDailyCommitWideLayout.current
}

@Composable
fun DailyCommitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    wide: Boolean = false,
    content: @Composable () -> Unit,
) {
    val sans = rememberGeistFontFamily()
    val mono = rememberGeistMonoFontFamily()
    val typeScale = remember(sans, mono) { dailyCommitTypographyScale(sans = sans, mono = mono) }
    val typography = remember(typeScale, wide) { dailyCommitTypography(scale = typeScale, wide = wide) }

    CompositionLocalProvider(
        LocalDailyCommitTypography provides typeScale,
        LocalDailyCommitDarkTheme provides darkTheme,
        LocalDailyCommitWideLayout provides wide,
    ) {
        MaterialTheme(
            colorScheme = dailyCommitColors(darkTheme),
            typography = typography,
            content = content,
        )
    }
}
