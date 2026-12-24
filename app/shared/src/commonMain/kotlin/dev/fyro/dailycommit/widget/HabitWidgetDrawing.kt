package dev.fyro.dailycommit.widget

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DAYS_IN_WEEK
import dev.fyro.dailycommit.components.GridColors
import dev.fyro.dailycommit.components.GridFrame
import dev.fyro.dailycommit.components.GridGeometry
import dev.fyro.dailycommit.components.HABIT_BADGE_ALPHA
import dev.fyro.dailycommit.components.HeatmapMark
import dev.fyro.dailycommit.components.defaultActionIcon
import dev.fyro.dailycommit.components.drawDay
import dev.fyro.dailycommit.components.drawWeek
import dev.fyro.dailycommit.components.gridGeometry
import dev.fyro.dailycommit.components.heatmap
import dev.fyro.dailycommit.components.motionSince
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.components.toImageVector
import kotlin.math.ceil
import kotlin.math.roundToInt

private val PADDING = 14.dp
private val SPACING = 10.dp
private val BADGE_SIZE = 40.dp
private val BADGE_ICON_SIZE = 21.dp
private val BUTTON_HEIGHT = 40.dp
private val ICON_BUTTON_WIDTH = 44.dp
private val LABEL_BUTTON_MIN_WIDTH = 82.dp

/** Lower widgets have no room for seven days above each other. */
private val MIN_HEIGHT_WITH_GRID = 140.dp
private val MIN_WIDTH_WITH_LABEL = 230.dp
private val MIN_ROW_WIDTH_WITH_BADGE = 200.dp
private val MIN_ROW_WIDTH_WITH_DAYS = 300.dp

/** A higher widget gets larger days up to this size, so that the grid stays a pattern. */
private val MAX_GRID_CELL = 18.dp
private val ROW_CELL = 10.dp
private val ROW_CELL_GAP = 2.dp

/** Draws the widget and returns the bounds of its button. */
internal fun DrawScope.drawHabit(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
): DpRect {
    val accent =
        widget.item.habit.color
            .toAccentColor(style.darkTheme)
    val button =
        when {
            size.height < MIN_HEIGHT_WITH_GRID.toPx() -> drawRow(widget, style, accent)
            size.width < MIN_WIDTH_WITH_LABEL.toPx() -> drawSquareCard(widget, style, accent)
            else -> drawCard(widget, style, accent)
        }
    return DpRect(button.left.toDp(), button.top.toDp(), button.right.toDp(), button.bottom.toDp())
}

/** Four by two: everything that the card on Today has, except for the stats. */
private fun DrawScope.drawCard(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
): Rect {
    val padding = PADDING.toPx()
    val label = style.line(widget.actionLabel, style.action)
    val labelWidth = label.size.width + (12.dp * 2 + 6.dp + DailyCommitTokens.IconSize.action).toPx()
    val buttonWidth = maxOf(LABEL_BUTTON_MIN_WIDTH.toPx(), labelWidth)
    val textLeft = padding + (BADGE_SIZE + SPACING).toPx()
    val textWidth = size.width - padding - buttonWidth - SPACING.toPx() - textLeft
    val lines = style.lines(widget, textWidth)
    val headerHeight = maxOf(BADGE_SIZE.toPx(), lines.sumOf { it.size.height }.toFloat())
    val grid = widgetGrid(top = padding + headerHeight + SPACING.toPx(), gap = 2.6.dp)
    val middle = grid.offset + padding + headerHeight / 2

    drawBadge(widget, accent, middle)
    drawLines(lines, textLeft, middle, style)
    drawGrid(widget, style, accent, grid)
    return drawButton(widget, style, accent, middle, buttonWidth, label)
}

/** Two by two: the name moves below the icon and the button. */
private fun DrawScope.drawSquareCard(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
): Rect {
    val padding = PADDING.toPx()
    val width = size.width - padding * 2
    val textTop = padding + (BADGE_SIZE + 7.dp).toPx()
    val spacing = 6.dp.toPx()
    val fullName = style.line(widget.item.habit.name, style.smallTitle)
    val progress = style.fitting(widget, width - fullName.size.width - spacing) ?: style.shortest(widget)
    val name =
        style.line(
            text = widget.item.habit.name,
            style = style.smallTitle,
            maxWidth = width - (progress?.let { it.size.width + spacing } ?: 0f),
        )
    val grid = widgetGrid(top = textTop + name.size.height + SPACING.toPx(), gap = 2.2.dp)
    val middle = grid.offset + padding + BADGE_SIZE.toPx() / 2

    drawBadge(widget, accent, middle)
    drawText(name, style.title, Offset(padding, grid.offset + textTop))
    if (progress != null) {
        val x = size.width - padding - progress.size.width
        drawText(progress, style.muted, Offset(x, grid.offset + textTop + name.firstBaseline - progress.firstBaseline))
    }
    drawGrid(widget, style, accent, grid)
    return drawButton(widget, style, accent, middle, ICON_BUTTON_WIDTH.toPx())
}

/** One row: the last seven days instead of the grid, and only the text when even they do not fit. */
private fun DrawScope.drawRow(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
): Rect {
    val spacing = SPACING.toPx()
    val middle = size.height / 2
    val button = drawButton(widget, style, accent, middle, ICON_BUTTON_WIDTH.toPx())
    var left = PADDING.toPx()
    var right = button.left - spacing
    if (size.width >= MIN_ROW_WIDTH_WITH_BADGE.toPx()) {
        drawBadge(widget, accent, middle)
        left += BADGE_SIZE.toPx() + spacing
    }
    if (size.width >= MIN_ROW_WIDTH_WITH_DAYS.toPx()) {
        val cell = ROW_CELL.toPx().roundToInt().toFloat()
        val step = cell + ROW_CELL_GAP.toPx().roundToInt()
        right -= step * (DAYS_IN_WEEK - 1) + cell
        val geometry = GridGeometry(right, top = middle - cell / 2, cell, columnStep = step, rowStep = step)
        val heatmap = widget.heatmap(weekCount = 2)
        val frame = gridFrame(widget, style, accent, geometry, weekCount = 2)
        heatmap.weeks
            .flatMap { it.days }
            .filter { it.mark != HeatmapMark.FUTURE }
            .takeLast(DAYS_IN_WEEK)
            .forEachIndexed { index, day -> drawDay(day, Offset(geometry.x(index), geometry.top), frame) }
        right -= spacing
    }
    drawLines(style.lines(widget, right - left), left, middle, style)
    return button
}

private class WidgetGrid(
    val geometry: GridGeometry,
    val weekCount: Int,
    /** Moves everything down when the largest days do not fill the height. */
    val offset: Float,
)

/** As many weeks as fit while the seven days of each fill the height below [top]. */
private fun DrawScope.widgetGrid(
    top: Float,
    gap: Dp,
): WidgetGrid {
    val padding = PADDING.toPx()
    val width = size.width - padding * 2
    val height = size.height - padding - top
    val gapPx = gap.toPx().roundToInt()
    val largestCell = ((height - gapPx * (DAYS_IN_WEEK - 1)) / DAYS_IN_WEEK).coerceIn(1f, MAX_GRID_CELL.toPx())
    val weekCount = ceil((width + gapPx) / (largestCell + gapPx)).toInt()
    val gridHeight = gridGeometry(width, weekCount, gapPx).height
    val offset = ((height - gridHeight) / 2).coerceAtLeast(0f).roundToInt()
    return WidgetGrid(
        geometry = gridGeometry(width, weekCount, gapPx, left = padding, top = top.roundToInt() + offset.toFloat()),
        weekCount = weekCount,
        offset = offset.toFloat(),
    )
}

private fun ActiveHabitWidget.heatmap(weekCount: Int) = item.habit.heatmap(item.totals, today, weekCount)

private fun DrawScope.drawGrid(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
    grid: WidgetGrid,
) {
    val frame = gridFrame(widget, style, accent, grid.geometry, grid.weekCount)
    widget.heatmap(grid.weekCount).weeks.forEachIndexed { index, week -> drawWeek(week, index, frame) }
}

private fun gridFrame(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
    geometry: GridGeometry,
    weekCount: Int,
): GridFrame {
    val phone = DailyCommitTokens.ContributionGrid.phone
    return GridFrame(
        today = widget.today,
        lastWeek = weekCount - 1,
        // A picture that does not move.
        motion = widget.heatmap(weekCount).motionSince(null),
        elapsed = 0f,
        geometry = geometry,
        radius = geometry.cell * (phone.radius / phone.cell),
        colors = GridColors(accent = accent, empty = style.empty, darkTheme = style.darkTheme),
    )
}

private fun DrawScope.drawBadge(
    widget: ActiveHabitWidget,
    accent: Color,
    middle: Float,
) {
    val badge = BADGE_SIZE.toPx()
    val topLeft = Offset(PADDING.toPx(), middle - badge / 2)
    drawTile(topLeft, Size(badge, badge), accent.copy(alpha = HABIT_BADGE_ALPHA))
    val icon = widget.item.habit.icon
    drawIcon(icon.toImageVector(), accent, topLeft + Offset(badge / 2, badge / 2), BADGE_ICON_SIZE)
}

/** Next to the right edge. Without a [label] the button has only its icon. */
private fun DrawScope.drawButton(
    widget: ActiveHabitWidget,
    style: WidgetStyle,
    accent: Color,
    middle: Float,
    width: Float,
    label: TextLayoutResult? = null,
): Rect {
    val isDone = widget.item.isActionDone
    val height = minOf(BUTTON_HEIGHT.toPx(), size.height)
    val left = size.width - PADDING.toPx() - width
    val bounds = Rect(Offset(left, middle - height / 2), Size(width, height))
    drawTile(bounds.topLeft, bounds.size, if (isDone) accent.copy(alpha = HABIT_BADGE_ALPHA) else accent)

    val contentColor = if (isDone) accent else style.onAccent
    val icon = DailyCommitTokens.IconSize.action
    val labelSpace = if (label != null) 6.dp.toPx() + label.size.width else 0f
    val contentLeft = bounds.center.x - (icon.toPx() + labelSpace) / 2
    val iconCenter = Offset(contentLeft + icon.toPx() / 2, middle)
    drawIcon(defaultActionIcon(widget.item.habit.type, isDone), contentColor, iconCenter, icon)
    if (label != null) {
        val x = contentLeft + icon.toPx() + 6.dp.toPx()
        drawText(label, contentColor, Offset(x, middle - label.size.height / 2f))
    }
    return bounds
}

internal fun DrawScope.drawTile(
    topLeft: Offset,
    size: Size,
    color: Color,
) = drawRoundRect(color, topLeft, size, CornerRadius(DailyCommitTokens.Radius.control.toPx()))
