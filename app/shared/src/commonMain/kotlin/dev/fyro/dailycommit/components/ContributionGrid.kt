package dev.fyro.dailycommit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7

@Composable
fun ContributionGrid(
    progressByDate: Map<LocalDate, Double>,
    accentColor: Color,
    endDate: LocalDate,
    modifier: Modifier = Modifier,
    weeks: Int = 16,
    cellSize: Dp = 12.dp,
    cellSpacing: Dp = 3.dp,
    cornerRadius: Dp = 3.dp,
) {
    if (weeks <= 0) return

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val startDate =
        remember(endDate, weeks) {
            val endWeekMonday = endDate.minus(endDate.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
            endWeekMonday.minus(weeks - 1, DateTimeUnit.WEEK)
        }

    val totalWidth = cellSize * weeks + cellSpacing * (weeks - 1)
    val totalHeight = cellSize * DAYS_IN_WEEK + cellSpacing * (DAYS_IN_WEEK - 1)

    Canvas(modifier = modifier.size(width = totalWidth, height = totalHeight)) {
        val cellPx = cellSize.toPx()
        val spacingPx = cellSpacing.toPx()
        val stepPx = cellPx + spacingPx
        val radiusPx = cornerRadius.toPx()
        val cellDrawSize = Size(cellPx, cellPx)
        val cellCornerRadius = CornerRadius(radiusPx, radiusPx)

        for (week in 0 until weeks) {
            for (day in 0 until DAYS_IN_WEEK) {
                val date = startDate.plus(week * DAYS_IN_WEEK + day, DateTimeUnit.DAY)
                if (date > endDate) continue

                val progress = progressByDate[date] ?: 0.0
                val color = resolveCellColor(progress, accentColor, emptyColor)

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x = week * stepPx, y = day * stepPx),
                    size = cellDrawSize,
                    cornerRadius = cellCornerRadius,
                )
            }
        }
    }
}

private fun resolveCellColor(
    progress: Double,
    accentColor: Color,
    emptyColor: Color,
): Color =
    when {
        progress <= 0.0 -> emptyColor
        progress < 0.25 -> accentColor.copy(alpha = 0.30f)
        progress < 0.50 -> accentColor.copy(alpha = 0.55f)
        progress < 0.75 -> accentColor.copy(alpha = 0.78f)
        else -> accentColor
    }
