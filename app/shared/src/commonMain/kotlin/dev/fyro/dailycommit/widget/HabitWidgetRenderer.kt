package dev.fyro.dailycommit.widget

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import dev.fyro.dailycommit.dailyCommitTypographyScale

/** The room for text hardly grows with its size, so larger text would hide more than it helps. */
private const val MAX_FONT_SCALE = 1.3f

class HabitWidgetImage(
    val bitmap: ImageBitmap,
    /** Where a tap runs the action. Null for a widget that is one large button. */
    val button: DpRect?,
)

/**
 * Draws the content of a widget as a picture, without its background.
 *
 * Home screens cannot show Compose, and their own text cannot use the font of the app.
 */
class HabitWidgetRenderer(
    sans: FontFamily,
    mono: FontFamily,
    private val fontFamilyResolver: FontFamily.Resolver,
) {
    private val typography = dailyCommitTypographyScale(sans = sans, mono = mono)

    fun render(
        widget: HabitWidget,
        size: DpSize,
        density: Density,
        darkTheme: Boolean,
        locales: LocaleList,
    ): HabitWidgetImage {
        val textDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_FONT_SCALE))
        val width = with(textDensity) { size.width.roundToPx() }.coerceAtLeast(1)
        val height = with(textDensity) { size.height.roundToPx() }.coerceAtLeast(1)
        val bitmap = ImageBitmap(width, height)
        val measurer = TextMeasurer(fontFamilyResolver, locales, textDensity, LayoutDirection.Ltr, cacheSize = 0)
        val style = WidgetStyle(typography, measurer, darkTheme)
        var button: DpRect? = null
        CanvasDrawScope().draw(
            density = textDensity,
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(bitmap),
            size = Size(width.toFloat(), height.toFloat()),
        ) {
            button =
                when (widget) {
                    is ActiveHabitWidget -> {
                        drawHabit(widget, style)
                    }

                    is ArchivedHabitWidget -> {
                        drawMessage(style.archived(widget.title, widget.message), style)
                        null
                    }

                    is WidgetWithoutHabit -> {
                        drawMessage(style.withoutHabit(widget.title, widget.message), style)
                        null
                    }
                }
        }
        return HabitWidgetImage(bitmap, button)
    }
}
