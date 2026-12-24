package dev.fyro.dailycommit.details

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.Ref
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.fyro.dailycommit.domain.StatisticsPeriod
import kotlin.math.sign

internal const val STATISTICS_CHANGE_MILLIS = 220
private const val TEXT_MILLIS = 155
private const val BAR_MILLIS = 240
private const val BAR_STEP_MILLIS = 6

/** Already visible at first, because an empty card between two periods would look like a flash. */
private const val FIRST_FRAME_ALPHA = 0.4f
private val TEXT_SHIFT = 3.dp
private val CHART_SHIFT = 7.dp

internal val StatisticsEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * How the statistics come in after a change of the period. Everything follows from the milliseconds since the
 * change and is read only while drawing, so a frame of the animation composes and measures nothing.
 *
 * @param side 1 when the new period is to the right of the previous one, -1 to the left, 0 when nothing changed.
 */
@Stable
internal class StatisticsMotion(
    val side: Int,
) {
    val sinceChange = Animatable(0f)
    val sinceChartSeen = Animatable(0f)

    /** From 0 to 1. Bars grow one after another, starting with the oldest. */
    fun barGrowth(index: Int): Float = eased(sinceChartSeen.value - index * BAR_STEP_MILLIS, BAR_MILLIS)

    fun entrance(millis: Int): Float = if (side == 0) 1f else eased(sinceChange.value, millis)
}

/** @param isChartSeen starts the bars, which wait until the user scrolls to them. */
@Composable
internal fun rememberStatisticsMotion(
    period: StatisticsPeriod,
    barCount: Int,
    isChartSeen: Boolean,
): StatisticsMotion {
    val previous = remember { Ref<StatisticsPeriod>() }
    val motion = remember(period) { StatisticsMotion(side = previous.value?.let { period.compareTo(it).sign } ?: 0) }
    SideEffect { previous.value = period }
    LaunchedEffect(motion) { motion.sinceChange.playFor(STATISTICS_CHANGE_MILLIS) }
    if (isChartSeen) {
        LaunchedEffect(motion) { motion.sinceChartSeen.playFor(BAR_MILLIS + (barCount - 1) * BAR_STEP_MILLIS) }
    }
    return motion
}

internal fun Modifier.textEntrance(motion: StatisticsMotion): Modifier =
    graphicsLayer {
        val progress = motion.entrance(TEXT_MILLIS)
        alpha = lerp(FIRST_FRAME_ALPHA, 1f, progress)
        translationY = TEXT_SHIFT.toPx() * (1f - progress)
    }

internal fun Modifier.chartEntrance(motion: StatisticsMotion): Modifier =
    graphicsLayer {
        val progress = motion.entrance(STATISTICS_CHANGE_MILLIS)
        alpha = lerp(FIRST_FRAME_ALPHA, 1f, progress)
        translationX = CHART_SHIFT.toPx() * motion.side * (1f - progress)
    }

private suspend fun Animatable<Float, AnimationVector1D>.playFor(millis: Int) {
    animateTo(millis.toFloat(), tween(millis, easing = LinearEasing))
}

private fun eased(
    elapsed: Float,
    millis: Int,
): Float = StatisticsEasing.transform((elapsed / millis).coerceIn(0f, 1f))
