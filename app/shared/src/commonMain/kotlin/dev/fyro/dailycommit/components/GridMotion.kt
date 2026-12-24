package dev.fyro.dailycommit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.Ref
import androidx.compose.ui.util.lerp
import kotlinx.datetime.LocalDate
import kotlin.math.hypot

private const val POP_MILLIS = 240
private const val REMOVE_MILLIS = 120
private const val COLUMN_MILLIS = 350
private const val RIPPLE_CELL_MILLIS = 220
private const val RIPPLE_STEP_MILLIS = 38
private const val RIPPLE_REACH = 6

/** The column and the ripple start when today's square has almost settled. */
private const val REWARD_DELAY_MILLIS = 170

private val EaseOut = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * How the grid moves after a change of today's progress. Every value follows from the milliseconds since the
 * change, so a new change can start over at any moment.
 */
@Immutable
internal data class GridMotion(
    private val before: Double,
    private val after: Double,
    private val reachesWeeklyGoal: Boolean = false,
    private val completesStreakWeek: Boolean = false,
) {
    private val hasRipple = reachesWeeklyGoal || completesStreakWeek
    private val isRemoved = after == 0.0 && before > 0

    val durationMillis: Int =
        when {
            hasRipple -> REWARD_DELAY_MILLIS + RIPPLE_REACH * RIPPLE_STEP_MILLIS + RIPPLE_CELL_MILLIS
            after > before -> POP_MILLIS
            isRemoved -> REMOVE_MILLIS
            else -> 0
        }

    /** A removed entry stays visible while it shrinks. */
    val todayProgress: Double = if (isRemoved) before else after

    fun todayScale(elapsed: Float): Float =
        when {
            after > before -> popScale(elapsed, isFirstEntry = before == 0.0)
            isRemoved -> 1f - (elapsed / REMOVE_MILLIS).coerceIn(0f, 1f)
            else -> 1f
        }

    /** How much of the column of the current week is tinted, from the top. */
    fun goalColumnFraction(elapsed: Float): Float =
        if (reachesWeeklyGoal) eased(elapsed - REWARD_DELAY_MILLIS, COLUMN_MILLIS) else 1f

    /** The ripple reaches a square later and weaker the further it is from today. */
    fun cellScale(
        weeksAway: Int,
        daysAway: Int,
        elapsed: Float,
    ): Float {
        val distance = hypot(weeksAway.toFloat(), daysAway.toFloat())
        if (!hasRipple || distance == 0f || distance >= RIPPLE_REACH) return 1f
        val progress = eased(elapsed - REWARD_DELAY_MILLIS - distance * RIPPLE_STEP_MILLIS, RIPPLE_CELL_MILLIS)
        val smallest = 0.72f + distance * 0.04f
        return if (progress < 0.4f) {
            lerp(1f, smallest, progress / 0.4f)
        } else {
            lerp(smallest, 1f, (progress - 0.4f) / 0.6f)
        }
    }
}

/** Grows slightly over the full size and settles. A day that already had an entry only bounces. */
internal fun popScale(
    elapsed: Float,
    isFirstEntry: Boolean,
): Float {
    val progress = eased(elapsed, POP_MILLIS)
    val start = if (isFirstEntry) 0f else 0.75f
    return if (progress < 0.65f) lerp(start, 1.2f, progress / 0.65f) else lerp(1.2f, 1f, (progress - 0.65f) / 0.35f)
}

/** Plays [popScale] when the progress of the shown [date] grows. */
@Composable
internal fun Modifier.popOnNewEntry(
    date: LocalDate,
    progress: Double,
): Modifier {
    val previous = remember(date) { Ref<Double>() }
    val before = remember(date, progress) { previous.value ?: progress }
    val clock = remember(date, progress) { Animatable(if (progress > before) 0f else POP_MILLIS.toFloat()) }
    SideEffect { previous.value = progress }
    LaunchedEffect(clock) { clock.animateTo(POP_MILLIS.toFloat(), tween(POP_MILLIS, easing = LinearEasing)) }
    return graphicsLayer {
        val scale = popScale(clock.value, isFirstEntry = before == 0.0)
        scaleX = scale
        scaleY = scale
    }
}

private fun eased(
    elapsed: Float,
    duration: Int,
): Float = EaseOut.transform((elapsed / duration).coerceIn(0f, 1f))

/** The motion from [previous] to this grid. Nothing moves in a new grid or after midnight. */
internal fun HabitHeatmap.motionSince(previous: HabitHeatmap?): GridMotion {
    val after = todayProgress()
    val before = previous?.takeIf { it.today == today }?.todayProgress() ?: after
    val isAdded = previous != null && after > before
    return GridMotion(
        before = before,
        after = after,
        reachesWeeklyGoal = isAdded && weeks.last().isGoalMet && !previous.weeks.last().isGoalMet,
        completesStreakWeek = isAdded && isFullStreakWeek && !previous.isFullStreakWeek,
    )
}

private fun HabitHeatmap.todayProgress(): Double =
    weeks
        .last()
        .days
        .first { it.date == today }
        .progress
