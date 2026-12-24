package dev.fyro.dailycommit.widget

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.DailyCommitTypography
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.dailyCommitColors

/** Colors and text of one drawn widget. */
internal class WidgetStyle(
    typography: DailyCommitTypography,
    private val measurer: TextMeasurer,
    val darkTheme: Boolean,
) {
    private val colors = dailyCommitColors(darkTheme)
    val title: Color = colors.onSurface
    val muted: Color = colors.onSurfaceVariant
    val empty: Color = colors.surfaceVariant
    val onAccent: Color = colors.onPrimary
    val tile: Color = colors.surfaceContainerHigh

    val largeTitle: TextStyle = typography.cardTitle.copy(fontSize = 16.sp, lineHeight = 20.sp)
    val smallTitle: TextStyle = typography.cardTitle.copy(fontSize = 14.sp, lineHeight = 18.sp)
    val action: TextStyle = typography.action
    private val progress: TextStyle = typography.progress.copy(fontSize = 12.sp, lineHeight = 17.sp)
    private val message: TextStyle = typography.label.copy(fontSize = 12.5.sp, lineHeight = 17.sp)

    fun line(
        text: String,
        style: TextStyle,
        maxWidth: Float = Float.POSITIVE_INFINITY,
    ): TextLayoutResult = paragraph(text, style, maxWidth, maxLines = 1)

    private fun paragraph(
        text: String,
        style: TextStyle,
        maxWidth: Float,
        maxLines: Int,
    ): TextLayoutResult =
        measurer.measure(
            text = text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
            constraints =
                if (maxWidth.isInfinite()) {
                    Constraints()
                } else {
                    Constraints(maxWidth = maxWidth.toInt().coerceAtLeast(0))
                },
        )

    /** The longest form of the progress that fits, or null. */
    fun fitting(
        widget: ActiveHabitWidget,
        maxWidth: Float,
    ): TextLayoutResult? =
        listOfNotNull(widget.progress, widget.shortProgress)
            .map { line(it, progress) }
            .firstOrNull { it.size.width <= maxWidth }

    fun shortest(widget: ActiveHabitWidget): TextLayoutResult? = widget.shortProgress?.let { line(it, progress) }

    /** The name and the progress. */
    fun lines(
        widget: ActiveHabitWidget,
        maxWidth: Float,
    ): List<TextLayoutResult> =
        listOf(
            line(widget.item.habit.name, largeTitle, maxWidth),
            fitting(widget, maxWidth) ?: line(widget.shortProgress ?: widget.progress, progress, maxWidth),
        )

    fun messageLines(
        content: WidgetMessage,
        maxWidth: Float,
        maxHeight: Float,
    ): List<TextLayoutResult> {
        val title = line(content.title, largeTitle.copy(fontSize = 15.sp), maxWidth)
        val lineHeight = line(content.message, message).size.height
        val lineCount = ((maxHeight - title.size.height) / lineHeight).toInt()
        val text = paragraph(content.message, message, maxWidth, maxLines = lineCount.coerceIn(1, 3))
        return listOf(title, text)
    }

    fun archived(
        title: String,
        message: String,
    ) = WidgetMessage(DailyCommitIcons.Archive, title, message)

    fun withoutHabit(
        title: String,
        message: String,
    ) = WidgetMessage(DailyCommitIcons.Plus, title, message)
}

internal class WidgetMessage(
    val icon: ImageVector,
    val title: String,
    val message: String,
)

private val PADDING = 14.dp
private val TILE_SIZE = 40.dp
private val MIN_WIDTH_WITH_TILE_IN_ROW = 200.dp

/** A widget without a grid that says what a tap does. */
internal fun DrawScope.drawMessage(
    content: WidgetMessage,
    style: WidgetStyle,
) {
    val padding = PADDING.toPx()
    val tile = TILE_SIZE.toPx()
    val width = size.width - padding * 2
    val height = size.height - padding * 2
    val wrapped = style.messageLines(content, width, height)
    val isStacked = tile + padding + wrapped.sumOf { it.size.height } <= height
    if (isStacked) {
        drawMessageTile(content, style, Offset(padding, padding))
        val textHeight = wrapped.sumOf { it.size.height }
        drawLines(wrapped, padding, size.height - padding - textHeight / 2f, style)
    } else {
        val middle = size.height / 2
        val hasTile = size.width >= MIN_WIDTH_WITH_TILE_IN_ROW.toPx()
        val left = if (hasTile) padding + tile + 10.dp.toPx() else padding
        if (hasTile) drawMessageTile(content, style, Offset(padding, middle - tile / 2))
        drawLines(style.messageLines(content, size.width - padding - left, height), left, middle, style)
    }
}

private fun DrawScope.drawMessageTile(
    content: WidgetMessage,
    style: WidgetStyle,
    topLeft: Offset,
) {
    val tile = TILE_SIZE.toPx()
    drawTile(topLeft, Size(tile, tile), style.tile)
    drawIcon(content.icon, style.muted, topLeft + Offset(tile / 2, tile / 2), 20.dp)
}

/** A title and muted text below it, centered on [middle]. */
internal fun DrawScope.drawLines(
    lines: List<TextLayoutResult>,
    left: Float,
    middle: Float,
    style: WidgetStyle,
) {
    var top = middle - lines.sumOf { it.size.height } / 2f
    lines.forEachIndexed { index, line ->
        drawText(line, if (index == 0) style.title else style.muted, Offset(left, top))
        top += line.size.height
    }
}

/** Draws the outlines of a Lucide icon. A vector painter would need a composition. */
internal fun DrawScope.drawIcon(
    icon: ImageVector,
    color: Color,
    center: Offset,
    iconSize: Dp,
) {
    val sizePx = iconSize.toPx()
    val scale = sizePx / icon.viewportWidth
    withTransform({
        translate(center.x - sizePx / 2, center.y - sizePx / 2)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        for (path in icon.root.filterIsInstance<VectorPath>()) {
            val stroke = Stroke(path.strokeLineWidth, cap = path.strokeLineCap, join = path.strokeLineJoin)
            drawPath(path.pathData.toPath(), color, style = stroke)
        }
    }
}
