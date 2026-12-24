package dev.fyro.dailycommit

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.geist_mono_variable
import dev.fyro.dailycommit.resources.geist_variable
import org.jetbrains.compose.resources.Font

/**
 * Semantic typography roles mirrored from docs/design/tokens.json.
 */
@Immutable
data class DailyCommitTypography(
    val pageTitle: TextStyle,
    val pageTitleWide: TextStyle,
    val detailTitle: TextStyle,
    val sheetTitle: TextStyle,
    val dialogTitle: TextStyle,
    val cardTitle: TextStyle,
    val cardTitleWide: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val action: TextStyle,
    val actionWide: TextStyle,
    val option: TextStyle,
    val date: TextStyle,
    val dateWide: TextStyle,
    val progress: TextStyle,
    val progressWide: TextStyle,
    val calendarDay: TextStyle,
    val gridLabel: TextStyle,
    val stat: TextStyle,
    val amount: TextStyle,
    val total: TextStyle,
    val share: TextStyle,
)

// Keep roles and measurements paired with docs/design/tokens.json.
fun dailyCommitTypographyScale(
    sans: FontFamily,
    mono: FontFamily,
): DailyCommitTypography =
    DailyCommitTypography(
        pageTitle = textStyle(sans, FontWeight.Bold, 34f, 40f, -1.5f),
        pageTitleWide = textStyle(sans, FontWeight.Bold, 42f, 48f, -1.9f),
        detailTitle = textStyle(sans, FontWeight.SemiBold, 27f, 34f, -1.0f),
        sheetTitle = textStyle(sans, FontWeight.SemiBold, 24f, 33f, -0.55f),
        dialogTitle = textStyle(sans, FontWeight.SemiBold, 21f, 29f, -0.55f),
        cardTitle = textStyle(sans, FontWeight.SemiBold, 17f, 22f, -0.55f),
        cardTitleWide = textStyle(sans, FontWeight.SemiBold, 22f, 27f, -0.55f),
        body = textStyle(sans, FontWeight.Normal, 15f, 21f, -0.15f),
        label = textStyle(sans, FontWeight.Medium, 13f, 18f, -0.15f),
        action = textStyle(sans, FontWeight.SemiBold, 14f, 19f, -0.15f),
        actionWide = textStyle(sans, FontWeight.SemiBold, 15f, 21f, -0.15f),
        option = textStyle(sans, FontWeight.Medium, 15f, 21f, 0f),
        date = textStyle(mono, FontWeight.Medium, 13f, 22f, -0.23f),
        dateWide = textStyle(mono, FontWeight.Medium, 14f, 22f, -0.23f),
        progress = textStyle(mono, FontWeight.Medium, 12.5f, 18f, -0.23f),
        progressWide = textStyle(mono, FontWeight.Medium, 15f, 22f, -0.23f),
        calendarDay = textStyle(mono, FontWeight.Medium, 14f, 19f, -0.25f),
        gridLabel = textStyle(mono, FontWeight.Medium, 11f, 16f, -0.25f),
        stat = textStyle(mono, FontWeight.SemiBold, 19f, 26f, -0.25f),
        amount = textStyle(mono, FontWeight.SemiBold, 28f, 38f, -0.25f),
        total = textStyle(mono, FontWeight.SemiBold, 16f, 22f, -0.25f),
        share = textStyle(mono, FontWeight.SemiBold, 38f, 46f, -2.0f),
    )

private fun textStyle(
    fontFamily: FontFamily,
    weight: FontWeight,
    sizeSp: Float,
    lineHeightSp: Float,
    trackingSp: Float,
): TextStyle =
    TextStyle(
        fontFamily = fontFamily,
        fontWeight = weight,
        fontSize = sizeSp.sp,
        lineHeight = lineHeightSp.sp,
        letterSpacing = trackingSp.sp,
    )

fun dailyCommitTypography(
    scale: DailyCommitTypography,
    wide: Boolean = false,
): Typography {
    val pageTitle = if (wide) scale.pageTitleWide else scale.pageTitle
    val cardTitle = if (wide) scale.cardTitleWide else scale.cardTitle
    val action = if (wide) scale.actionWide else scale.action
    val date = if (wide) scale.dateWide else scale.date
    val progress = if (wide) scale.progressWide else scale.progress

    return Typography(
        displaySmall = pageTitle,
        headlineLarge = pageTitle,
        headlineMedium = scale.detailTitle,
        headlineSmall = scale.sheetTitle,
        titleLarge = scale.sheetTitle,
        titleMedium = cardTitle,
        titleSmall = scale.stat,
        bodyLarge = scale.body,
        bodyMedium = scale.body,
        bodySmall = progress,
        labelLarge = action,
        labelMedium = scale.label,
        labelSmall = date,
    )
}

@Composable
internal fun rememberGeistFontFamily(): FontFamily {
    val regular = Font(Res.font.geist_variable, weight = FontWeight.Normal)
    val medium = Font(Res.font.geist_variable, weight = FontWeight.Medium)
    val semiBold = Font(Res.font.geist_variable, weight = FontWeight.SemiBold)
    val bold = Font(Res.font.geist_variable, weight = FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

@Composable
internal fun rememberGeistMonoFontFamily(): FontFamily {
    val regular = Font(Res.font.geist_mono_variable, weight = FontWeight.Normal)
    val medium = Font(Res.font.geist_mono_variable, weight = FontWeight.Medium)
    val semiBold = Font(Res.font.geist_mono_variable, weight = FontWeight.SemiBold)
    val bold = Font(Res.font.geist_mono_variable, weight = FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

internal val LocalDailyCommitTypography =
    staticCompositionLocalOf {
        dailyCommitTypographyScale(sans = FontFamily.SansSerif, mono = FontFamily.Monospace)
    }
