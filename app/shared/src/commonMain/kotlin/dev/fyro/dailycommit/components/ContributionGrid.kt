package dev.fyro.dailycommit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.Ref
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
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.weekday_friday_letter
import dev.fyro.dailycommit.resources.weekday_monday_letter
import dev.fyro.dailycommit.resources.weekday_sunday_letter
import dev.fyro.dailycommit.resources.weekday_wednesday_letter
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.shortLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor
import kotlin.math.roundToInt

private val WEEKDAY_LABELS =
    listOf(
        0 to Res.string.weekday_monday_letter,
        2 to Res.string.weekday_wednesday_letter,
        4 to Res.string.weekday_friday_letter,
        6 to Res.string.weekday_sunday_letter,
    )
private val WEEKDAY_LABEL_WIDTH = 26.dp
private val LABEL_GAP = 6.dp

internal const val GOAL_WEEK_ALPHA_DARK = 0.28f
internal const val GOAL_WEEK_ALPHA_LIGHT = 0.18f

internal fun goalWeekAlpha(darkTheme: Boolean): Float = if (darkTheme) GOAL_WEEK_ALPHA_DARK else GOAL_WEEK_ALPHA_LIGHT

private data class GridColors(
    val accent: Color,
    val empty: Color,
    val label: Color,
    val darkTheme: Boolean,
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

/** Everything that stays the same for all weeks of one drawn frame. */
private class GridFrame(
    val today: LocalDate,
    val lastWeek: Int,
    val motion: GridMotion,
    val elapsed: Float,
    val geometry: GridGeometry,
    val radius: Float,
    val colors: GridColors,
)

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
    val weekdayNames =
        if (showLabels) WEEKDAY_LABELS.map { (day, letter) -> day to stringResource(letter) } else emptyList()
    val monthNames = if (showLabels) Month.entries.map { stringResource(it.shortLabel) } else emptyList()
    val colors =
        GridColors(
            accent = accentColor,
            empty = MaterialTheme.colorScheme.surfaceVariant,
            label = MaterialTheme.colorScheme.onSurfaceVariant,
            darkTheme = DailyCommitTheme.isDark,
        )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val weekdayLabels =
            remember(weekdayNames, textMeasurer, labelStyle) {
                weekdayNames.map { (day, text) -> day to textMeasurer.measure(text, labelStyle) }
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
            remember(grid, geometry, monthNames, textMeasurer, labelStyle) {
                if (showLabels) {
                    monthLabels(grid, geometry, monthNames, textMeasurer, labelStyle, constraints.maxWidth)
                } else {
                    emptyList()
                }
            }

        val description = remember(grid) { grid.description() }.asString()
        val previousGrid = remember { Ref<HabitHeatmap>() }
        val motion = remember(grid) { grid.motionSince(previousGrid.value) }
        val clock = remember(grid) { Animatable(0f) }
        SideEffect { previousGrid.value = grid }
        LaunchedEffect(clock) {
            clock.animateTo(motion.durationMillis.toFloat(), tween(motion.durationMillis, easing = LinearEasing))
        }

        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { geometry.height.toDp() })
                    .semantics { contentDescription = description },
        ) {
            monthLabels.forEach { (x, text) -> drawText(text, colors.label, Offset(x, 0f)) }
            weekdayLabels.forEach { (day, text) ->
                val y = geometry.y(day) + (geometry.cell - text.size.height) / 2
                drawText(text, colors.label, Offset(0f, y))
            }
            val frame =
                GridFrame(
                    today = grid.today,
                    lastWeek = grid.weeks.lastIndex,
                    motion = motion,
                    elapsed = clock.value,
                    geometry = geometry,
                    radius = sizes.radius.toPx(),
                    colors = colors,
                )
            grid.weeks.forEachIndexed { index, week -> drawWeek(week, index, frame) }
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
    monthNames: List<String>,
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
        val text = textMeasurer.measure(monthNames[labeledDay.date.month.ordinal], style)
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
    weekIndex: Int,
    frame: GridFrame,
) {
    val geometry = frame.geometry
    val colors = frame.colors
    val x = geometry.x(weekIndex)
    val weeksAway = frame.lastWeek - weekIndex
    val tintedFraction =
        when {
            !week.isGoalMet -> 0f
            weeksAway == 0 -> frame.motion.goalColumnFraction(frame.elapsed)
            else -> 1f
        }
    val tintedHeight = (geometry.height - geometry.top) * tintedFraction
    if (tintedHeight > 0f) {
        drawRoundRect(
            color = colors.accent.copy(alpha = goalWeekAlpha(colors.darkTheme)),
            topLeft = Offset(x, geometry.top),
            size = Size(geometry.cell, tintedHeight),
            cornerRadius = CornerRadius(frame.radius),
        )
    }
    week.days.forEachIndexed { index, day ->
        val origin = Offset(x, geometry.y(index))
        val daysAway = index - (frame.today.dayOfWeek.isoDayNumber - 1)
        val scale = frame.motion.cellScale(weeksAway, daysAway, frame.elapsed)
        when {
            day.date == frame.today -> {
                drawToday(origin, frame)
            }

            day.mark == HeatmapMark.ENTRY -> {
                drawSquare(
                    color = progressColor(day.progress, colors.accent, colors.darkTheme),
                    origin = origin,
                    size = geometry.cell,
                    radius = frame.radius,
                    scale = scale,
                )
            }

            // The tinted column is the background of a week that met its goal, once it gets this far down
            day.mark == HeatmapMark.EMPTY && (!week.isGoalMet || origin.y >= geometry.top + tintedHeight) -> {
                drawSquare(colors.empty, origin, geometry.cell, frame.radius, scale)
            }
        }
    }
}

/** A ring around the day, with a smaller square inside once there is an entry. */
private fun DrawScope.drawToday(
    origin: Offset,
    frame: GridFrame,
) {
    val ring = 1.5.dp.toPx()
    val cell = frame.geometry.cell
    val accent = frame.colors.accent
    drawOutline(accent, origin, cell, frame.radius + 0.7.dp.toPx(), width = ring)
    val progress = frame.motion.todayProgress
    if (progress > 0) {
        val inset = ring + 1.25.dp.toPx()
        drawSquare(
            color = progressColor(progress, accent, frame.colors.darkTheme),
            origin = origin + Offset(inset, inset),
            size = cell - inset * 2,
            radius = frame.radius / 2,
            scale = frame.motion.todayScale(frame.elapsed),
        )
    }
}

/** Scaled around its center. */
private fun DrawScope.drawSquare(
    color: Color,
    origin: Offset,
    size: Float,
    radius: Float,
    scale: Float,
) {
    val scaled = size * scale
    val inset = (size - scaled) / 2
    drawRoundRect(color, origin + Offset(inset, inset), Size(scaled, scaled), CornerRadius(radius * scale))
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
    darkTheme: Boolean = true,
): Color =
    when {
        progress < 0.25 -> accentColor.copy(alpha = if (darkTheme) 0.72f else 0.80f)
        progress < 0.50 -> accentColor.copy(alpha = if (darkTheme) 0.81f else 0.87f)
        progress < 0.75 -> accentColor.copy(alpha = if (darkTheme) 0.90f else 0.93f)
        else -> accentColor
    }
