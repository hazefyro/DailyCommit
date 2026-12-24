package dev.fyro.dailycommit.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlin.math.floor
import kotlin.math.roundToInt

internal const val GOAL_WEEK_ALPHA_DARK = 0.28f
internal const val GOAL_WEEK_ALPHA_LIGHT = 0.18f

internal fun goalWeekAlpha(darkTheme: Boolean): Float = if (darkTheme) GOAL_WEEK_ALPHA_DARK else GOAL_WEEK_ALPHA_LIGHT

internal data class GridColors(
    val accent: Color,
    val empty: Color,
    val darkTheme: Boolean,
)

/** Whole pixel cells, spread so that the first and last week touch the edges. */
internal class GridGeometry(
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
internal class GridFrame(
    val today: LocalDate,
    val lastWeek: Int,
    val motion: GridMotion,
    val elapsed: Float,
    val geometry: GridGeometry,
    val radius: Float,
    val colors: GridColors,
)

/** Fills [width] with [weekCount] weeks and leaves about [gap] between the days. */
internal fun gridGeometry(
    width: Float,
    weekCount: Int,
    gap: Int,
    left: Float = 0f,
    top: Float = 0f,
): GridGeometry {
    val cell = floor((width - gap * (weekCount - 1)) / weekCount).coerceAtLeast(1f)
    return GridGeometry(
        left = left,
        top = top,
        cell = cell,
        columnStep = if (weekCount > 1) (floor(width) - cell) / (weekCount - 1) else 0f,
        rowStep = cell + gap,
    )
}

/** Rounds to the nearest count, so cells grow or shrink slightly to fill [width] exactly. */
internal fun weeksThatFit(
    width: Dp,
    cell: Dp,
    gap: Dp,
): Int = ((width + gap) / (cell + gap)).roundToInt().coerceAtLeast(1)

internal fun DrawScope.drawWeek(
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
        // The tinted column is the background of a week that met its goal, once it gets this far down
        val isOnTint = week.isGoalMet && origin.y < geometry.top + tintedHeight
        if (!isOnTint || day.mark != HeatmapMark.EMPTY || day.date == frame.today) {
            drawDay(day, origin, frame, scale = frame.motion.cellScale(weeksAway, daysAway, frame.elapsed))
        }
    }
}

internal fun DrawScope.drawDay(
    day: HeatmapDay,
    origin: Offset,
    frame: GridFrame,
    scale: Float = 1f,
) {
    val colors = frame.colors
    val cell = frame.geometry.cell
    when {
        day.date == frame.today -> {
            drawToday(origin, frame)
        }

        day.mark == HeatmapMark.ENTRY -> {
            val color = progressColor(day.progress, colors.accent, colors.darkTheme)
            drawSquare(color, origin, cell, frame.radius, scale)
        }

        day.mark == HeatmapMark.EMPTY -> {
            drawSquare(colors.empty, origin, cell, frame.radius, scale)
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
