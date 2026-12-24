package dev.fyro.dailycommit.details

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsBar
import dev.fyro.dailycommit.text.asString

private const val LABELS_THAT_FIT = 6
private const val NUMBERS_THAT_FIT = 12
private const val BAR_CHANGE_MILLIS = 240
private const val BAR_WIDTH_FRACTION = 0.72f
private const val VISIBLE_FRACTION = 0.3f
private val BAR_MAX_WIDTH = 26.dp
private val BAR_MAX_HEIGHT = 124.dp
private val BAR_RADIUS = 4.dp
private val NUMBER_GAP = 4.dp
private val TEXT_GAP = 2.dp

/**
 * @param showMissed draws the days that were not done above each bar, for a habit planned on every day.
 * @param onSeen called when the user can see the chart, also more than once.
 */
@Composable
internal fun HabitStatisticsChart(
    statistics: HabitStatistics,
    showMissed: Boolean,
    accentColor: Color,
    motion: StatisticsMotion,
    onSeen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bars = statistics.bars
    val scale = if (showMissed) statistics.barSize.maxDays else bars.maxOf { it.daysDone }.coerceAtLeast(1)
    val labelStep = stepBetween(bars.size, LABELS_THAT_FIT)
    val numberStep = stepBetween(bars.size, NUMBERS_THAT_FIT)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .onVisibilityChanged(minFractionVisible = VISIBLE_FRACTION) { isVisible -> if (isVisible) onSeen() }
                .chartEntrance(motion),
    ) {
        bars.forEachIndexed { index, bar ->
            // Counted from the current bar, which always has its label.
            val age = bars.lastIndex - index
            key(statistics.period, bar.start) {
                val description =
                    if (bar.daysCounted > 0) formatBarDescription(bar, statistics.barSize).asString() else null
                ChartColumn(
                    bar = bar,
                    label = if (age % labelStep == 0) formatBarLabel(bar, statistics.barSize).asString() else null,
                    labelSlots = labelStep,
                    showNumber = age % numberStep == 0,
                    scale = scale,
                    showMissed = showMissed,
                    accentColor = accentColor,
                    barsBefore = index,
                    barsAfter = age,
                    growth = { motion.barGrowth(index) },
                    modifier =
                        Modifier.weight(1f).clearAndSetSemantics {
                            if (description != null) contentDescription = description
                        },
                )
            }
        }
    }
}

/** Every how many bars a text fits, when only [limit] of them fit next to each other. */
private fun stepBetween(
    count: Int,
    limit: Int,
): Int = (count + limit - 1) / limit

@Composable
private fun ChartColumn(
    bar: StatisticsBar,
    label: String?,
    labelSlots: Int,
    showNumber: Boolean,
    scale: Int,
    showMissed: Boolean,
    accentColor: Color,
    barsBefore: Int,
    barsAfter: Int,
    growth: () -> Float,
    modifier: Modifier = Modifier,
) {
    val labelStyle = DailyCommitTheme.typography.gridLabel
    val lineHeight = with(LocalDensity.current) { labelStyle.lineHeight.toDp() }
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val missedColor = MaterialTheme.colorScheme.surfaceVariant
    val isCurrent = barsAfter == 0
    val done = animateBar(bar.daysDone, scale)
    val whole = animateBar(if (showMissed) bar.daysCounted else bar.daysDone, scale)

    Column(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(BAR_MAX_HEIGHT + NUMBER_GAP + lineHeight)
                    .drawBehind {
                        if (showMissed) drawBar(whole.value, missedColor)
                        drawBar(done.value * growth(), accentColor)
                        val line = DailyCommitTokens.Layout.borderWidth.toPx()
                        drawRect(lineColor, topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
                    },
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (showNumber && bar.daysCounted > 0) {
                ChartText(
                    text = bar.daysDone.toString(),
                    slots = 1,
                    barsBefore = barsBefore,
                    barsAfter = barsAfter,
                    color = if (isCurrent) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier.offset {
                            IntOffset(0, -(BAR_MAX_HEIGHT * whole.value + NUMBER_GAP).roundToPx())
                        },
                )
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(lineHeight),
            contentAlignment = Alignment.Center,
        ) {
            if (label != null) {
                ChartText(
                    text = label,
                    slots = labelSlots,
                    barsBefore = barsBefore,
                    barsAfter = barsAfter,
                    color =
                        when {
                            isCurrent -> accentColor
                            bar.daysCounted == 0 -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    isBold = isCurrent,
                )
            }
        }
    }
}

/** Moves to a new height when an entry changes. */
@Composable
private fun animateBar(
    days: Int,
    scale: Int,
): State<Float> = animateFloatAsState(days / scale.toFloat(), tween(BAR_CHANGE_MILLIS, easing = StatisticsEasing))

/** Rounded only at the top. The rounded bottom lies below the edge. */
private fun DrawScope.drawBar(
    fraction: Float,
    color: Color,
) {
    val height = BAR_MAX_HEIGHT.toPx() * fraction
    if (height <= 0f) return
    val width = minOf(size.width * BAR_WIDTH_FRACTION, BAR_MAX_WIDTH.toPx())
    val radius = BAR_RADIUS.toPx()
    clipRect {
        drawRoundRect(
            color = color,
            topLeft = Offset((size.width - width) / 2, size.height - height),
            size = Size(width, height + radius),
            cornerRadius = CornerRadius(radius),
        )
    }
}

/**
 * Centered on its bar, but never outside the chart. Gets smaller when a large font size does not fit.
 *
 * @param slots how many bars are between this text and the next one.
 * @param barsBefore how many bars the text can cover on the left, and [barsAfter] on the right.
 */
@Composable
private fun ChartText(
    text: String,
    slots: Int,
    barsBefore: Int,
    barsAfter: Int,
    color: Color,
    modifier: Modifier = Modifier,
    isBold: Boolean = false,
) {
    val style = DailyCommitTheme.typography.gridLabel
    Text(
        text = text,
        style = if (isBold) style.copy(fontWeight = FontWeight.Bold) else style,
        color = color,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        modifier =
            modifier.layout { measurable, constraints ->
                val slot = constraints.maxWidth
                // Leaves room for a text that moves towards its neighbor at the edge of the chart.
                val maxWidth = (slot * (slots + 1) / 2 - TEXT_GAP.roundToPx()).coerceAtLeast(0)
                val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxWidth))
                val lastX = slot * (barsAfter + 1) - placeable.width
                layout(slot, placeable.height) {
                    val x = ((slot - placeable.width) / 2).coerceAtMost(lastX).coerceAtLeast(-slot * barsBefore)
                    placeable.placeRelative(x, 0)
                }
            },
    )
}
