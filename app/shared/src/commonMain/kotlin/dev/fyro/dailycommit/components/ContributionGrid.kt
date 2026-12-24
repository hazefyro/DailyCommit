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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource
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
            darkTheme = DailyCommitTheme.isDark,
        )
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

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
                    gridGeometry(gridWidth, weekCount, gap, left = left, top = labelHeight.toFloat())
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
            monthLabels.forEach { (x, text) -> drawText(text, labelColor, Offset(x, 0f)) }
            weekdayLabels.forEach { (day, text) ->
                val y = geometry.y(day) + (geometry.cell - text.size.height) / 2
                drawText(text, labelColor, Offset(0f, y))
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
