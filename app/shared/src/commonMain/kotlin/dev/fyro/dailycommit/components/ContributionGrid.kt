package dev.fyro.dailycommit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.today.shortMonthLabel
import kotlin.math.floor
import kotlin.math.roundToInt

private val WEEKDAY_LABELS = listOf(0 to "M", 2 to "W", 4 to "F", 6 to "S")
private val WEEKDAY_LABEL_WIDTH = 26.dp
private val LABEL_GAP = 6.dp

internal const val GOAL_WEEK_ALPHA = 0.28f

private data class GridColors(
    val accent: Color,
    val outline: Color,
    val dotOnGoalWeek: Color,
    val label: Color,
)

/** Whole pixel cells, spread so that the first and last week touch the edges. */
private class GridGeometry(
    val left: Float,
    val top: Float,
    val cell: Float,
    private val columnStep: Float,
    private val rowStep: Float,
) {
    val height = top + rowStep * (DAYS_IN_WEEK - 1) + cell

    fun x(week: Int): Float = left + (week * columnStep).roundToInt()

    fun y(day: Int): Float = top + day * rowStep
}

/**
 * Draws as many weeks as fit in the available width, ending with the current one.
 *
 * @param heatmap builds the days for the given number of weeks.
 * @param showLabels adds month names above and weekday letters on the left.
 */
@Composable
internal fun ContributionGrid(
    heatmap: (weekCount: Int) -> HabitHeatmap,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showLabels: Boolean = false,
) {
    val sizes = if (showLabels) DailyCommitTokens.ContributionGrid.wide else DailyCommitTokens.ContributionGrid.phone
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = DailyCommitTheme.typography.gridLabel
    val colors =
        GridColors(
            accent = accentColor,
            outline = MaterialTheme.colorScheme.outline,
            dotOnGoalWeek = MaterialTheme.colorScheme.onSurfaceVariant,
            label = MaterialTheme.colorScheme.onSurfaceVariant,
        )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val weekdayLabels =
            remember(showLabels, textMeasurer, labelStyle) {
                if (showLabels) {
                    WEEKDAY_LABELS.map { (day, text) ->
                        day to textMeasurer.measure(text, labelStyle)
                    }
                } else {
                    emptyList()
                }
            }
        val left = with(density) { gridStart(weekdayLabels) }
        val gridWidth = with(density) { maxWidth.toPx() } - left
        val weekCount = with(density) { weeksThatFit(gridWidth.toDp(), sizes.cell, sizes.gap) }
        val grid = remember(heatmap, weekCount) { heatmap(weekCount) }
        val geometry =
            remember(density, gridWidth, weekCount, sizes, weekdayLabels) {
                with(density) {
                    val labelHeight = weekdayLabels.maxOfOrNull { it.second.size.height + LABEL_GAP.roundToPx() } ?: 0
                    val gap = sizes.gap.toPx().roundToInt()
                    val cell = floor((gridWidth - gap * (weekCount - 1)) / weekCount).coerceAtLeast(1f)
                    GridGeometry(
                        left = left,
                        top = labelHeight.toFloat(),
                        cell = cell,
                        columnStep = if (weekCount > 1) (floor(gridWidth) - cell) / (weekCount - 1) else 0f,
                        rowStep = cell + gap,
                    )
                }
            }
        val monthLabels =
            remember(grid, geometry, showLabels, textMeasurer, labelStyle) {
                if (showLabels) {
                    monthLabels(grid, geometry, textMeasurer, labelStyle, constraints.maxWidth)
                } else {
                    emptyList()
                }
            }

        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { geometry.height.toDp() })
                    .semantics { contentDescription = grid.description() },
        ) {
            monthLabels.forEach { (x, text) -> drawText(text, colors.label, Offset(x, 0f)) }
            weekdayLabels.forEach { (day, text) ->
                val y = geometry.y(day) + (geometry.cell - text.size.height) / 2
                drawText(text, colors.label, Offset(0f, y))
            }
            grid.weeks.forEachIndexed { index, week ->
                drawWeek(week, grid, geometry.x(index), geometry, sizes.radius.toPx(), colors)
            }
        }
    }
}

private fun Density.gridStart(weekdayLabels: List<Pair<Int, TextLayoutResult>>): Float {
    val widest = weekdayLabels.maxOfOrNull { it.second.size.width } ?: return 0f
    return maxOf(WEEKDAY_LABEL_WIDTH.roundToPx(), widest + LABEL_GAP.roundToPx()).toFloat()
}

/** Rounds to the nearest count, so cells grow or shrink slightly to fill [width] exactly. */
internal fun weeksThatFit(
    width: Dp,
    cell: Dp,
    gap: Dp,
): Int = ((width + gap) / (cell + gap)).roundToInt().coerceAtLeast(1)

/** Month names over the week with the first day of the month, without overlaps. */
private fun monthLabels(
    grid: HabitHeatmap,
    geometry: GridGeometry,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidth: Int,
): List<Pair<Float, TextLayoutResult>> {
    val minGap = geometry.cell / 2
    val labels = mutableListOf<Pair<Float, TextLayoutResult>>()
    // From the right, because the newest months matter most and the first one may be cut off.
    var limit = maxWidth + minGap
    for (index in grid.weeks.indices.reversed()) {
        val days = grid.weeks[index].days
        val labeledDay = days.firstOrNull { it.date.day == 1 } ?: days.first().takeIf { index == 0 } ?: continue
        val text = textMeasurer.measure(shortMonthLabel(labeledDay.date.month), style)
        val x = minOf(geometry.x(index), (maxWidth - text.size.width).toFloat())
        if (x + text.size.width + minGap <= limit) {
            labels += x to text
            limit = x
        }
    }
    return labels
}

private fun DrawScope.drawWeek(
    week: HeatmapWeek,
    grid: HabitHeatmap,
    x: Float,
    geometry: GridGeometry,
    radius: Float,
    colors: GridColors,
) {
    val cell = Size(geometry.cell, geometry.cell)
    if (week.isGoalMet) {
        drawRoundRect(
            color = colors.accent.copy(alpha = GOAL_WEEK_ALPHA),
            topLeft = Offset(x, geometry.top),
            size = Size(geometry.cell, geometry.height - geometry.top),
            cornerRadius = CornerRadius(radius),
        )
    }
    week.days.forEachIndexed { index, day ->
        val origin = Offset(x, geometry.y(index))
        when {
            day.date == grid.today -> {
                drawToday(day, origin, geometry.cell, radius, colors.accent)
            }

            day.mark == HeatmapMark.ENTRY -> {
                drawRoundRect(progressColor(day.progress, colors.accent), origin, cell, CornerRadius(radius))
            }

            day.mark == HeatmapMark.EMPTY -> {
                drawOutline(colors.outline, origin, geometry.cell, radius, width = 1.dp.toPx())
            }

            day.mark == HeatmapMark.DOT -> {
                drawCircle(
                    color = if (week.isGoalMet) colors.dotOnGoalWeek else colors.outline,
                    radius = 1.5.dp.toPx(),
                    center = origin + Offset(geometry.cell / 2, geometry.cell / 2),
                )
            }
        }
    }
}

/** A ring around the day, with a smaller square inside once there is an entry. */
private fun DrawScope.drawToday(
    day: HeatmapDay,
    origin: Offset,
    cell: Float,
    radius: Float,
    accent: Color,
) {
    val ring = 1.5.dp.toPx()
    drawOutline(accent, origin, cell, radius + 0.7.dp.toPx(), width = ring)
    if (day.mark == HeatmapMark.ENTRY) {
        val inset = ring + 1.25.dp.toPx()
        val size = cell - inset * 2
        drawRoundRect(
            color = progressColor(day.progress, accent),
            topLeft = origin + Offset(inset, inset),
            size = Size(size, size),
            cornerRadius = CornerRadius(radius / 2),
        )
    }
}

private fun DrawScope.drawOutline(
    color: Color,
    origin: Offset,
    cell: Float,
    radius: Float,
    width: Float,
) {
    drawRoundRect(
        color = color,
        topLeft = origin + Offset(width / 2, width / 2),
        size = Size(cell - width, cell - width),
        cornerRadius = CornerRadius(radius - width / 2),
        style = Stroke(width),
    )
}

internal fun progressColor(
    progress: Double,
    accentColor: Color,
): Color =
    when {
        progress < 0.25 -> accentColor.copy(alpha = 0.72f)
        progress < 0.50 -> accentColor.copy(alpha = 0.81f)
        progress < 0.75 -> accentColor.copy(alpha = 0.90f)
        else -> accentColor
    }
