package dev.fyro.dailycommit.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.today_empty_action
import dev.fyro.dailycommit.resources.today_empty_message
import dev.fyro.dailycommit.resources.today_empty_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private const val HERO_COLS = 15
private const val HERO_ROWS = 6

private val HERO_ACCENT_CELLS: Map<Pair<Int, Int>, Float> =
    mapOf(
        (2 to 1) to 0.55f,
        (3 to 2) to 0.80f,
        (4 to 2) to 0.90f,
        (5 to 4) to 0.95f,
        (6 to 5) to 0.85f,
        (9 to 1) to 0.95f,
        (10 to 2) to 0.95f,
        (11 to 4) to 0.85f,
        (12 to 4) to 0.75f,
        (13 to 3) to 0.70f,
    )

@Composable
internal fun TodayEmptyState(
    onCreateFirstHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkTheme = DailyCommitTheme.isDark
    val emerald = remember(darkTheme) { HabitColor.EMERALD.toAccentColor(darkTheme) }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyStateGridGraphic(accentColor = emerald)

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.today_empty_title),
            style = DailyCommitTheme.typography.detailTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(Res.string.today_empty_message),
            style = DailyCommitTheme.typography.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onCreateFirstHabit,
            shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.primaryActionHeight),
        ) {
            Icon(
                imageVector = DailyCommitIcons.Plus,
                contentDescription = null,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.today_empty_action),
                style =
                    if (DailyCommitTheme.isWide) {
                        DailyCommitTheme.typography.actionWide
                    } else {
                        DailyCommitTheme.typography.action
                    },
            )
        }
    }
}

@Composable
private fun EmptyStateGridGraphic(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant
    val cellSize = 14.dp
    val cellGap = 5.dp
    val cornerRadius = 4.dp
    val totalWidth = cellSize * HERO_COLS + cellGap * (HERO_COLS - 1)
    val totalHeight = cellSize * HERO_ROWS + cellGap * (HERO_ROWS - 1)

    Box(
        modifier = modifier.size(width = totalWidth, height = totalHeight),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cellPx = cellSize.toPx()
            val gapPx = cellGap.toPx()
            val stepPx = cellPx + gapPx
            val radiusPx = cornerRadius.toPx()
            val sizePx = Size(cellPx, cellPx)
            val corner = CornerRadius(radiusPx, radiusPx)
            val centerCol = (HERO_COLS - 1) / 2f
            val centerRow = (HERO_ROWS - 1) / 2f

            for (col in 0 until HERO_COLS) {
                for (row in 0 until HERO_ROWS) {
                    val colFade = 1f - (abs(col - centerCol) / (centerCol + 1.5f))
                    val rowFade = 1f - (abs(row - centerRow) / (centerRow + 2.5f))
                    val edgeFade = (colFade * rowFade).coerceIn(0.14f, 1f)

                    val accentAlpha = HERO_ACCENT_CELLS[col to row]
                    val color =
                        if (accentAlpha != null) {
                            accentColor.copy(alpha = (accentAlpha * edgeFade).coerceIn(0.25f, 1f))
                        } else {
                            emptyCellColor.copy(alpha = edgeFade * 0.9f)
                        }

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x = col * stepPx, y = row * stepPx),
                        size = sizePx,
                        cornerRadius = corner,
                    )
                }
            }
        }

        HabitIconBadge(
            icon = HabitIcon.TERMINAL,
            accentColor = accentColor,
            solid = true,
            containerSize = 56.dp,
            iconSize = 28.dp,
        )
    }
}
