package dev.fyro.dailycommit.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.domain.StatisticsPeriod
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val LABEL_COLOR_MILLIS = 150
private val SWITCH_SHAPE = RoundedCornerShape(13.dp)
private val THUMB_SHAPE = RoundedCornerShape(10.dp)

/** The thumb slides to the selected period. Its position and the label colors change without a recomposition. */
@Composable
internal fun StatisticsPeriodSwitch(
    selected: StatisticsPeriod,
    onSelect: (StatisticsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbPosition =
        animateFloatAsState(selected.ordinal.toFloat(), tween(STATISTICS_CHANGE_MILLIS, easing = StatisticsEasing))

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(SWITCH_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .slidingSegment(StatisticsPeriod.entries.size, thumbPosition)
                    .shadow(1.dp, THUMB_SHAPE)
                    .background(MaterialTheme.colorScheme.surface, THUMB_SHAPE),
        )
        Row(modifier = Modifier.selectableGroup()) {
            StatisticsPeriod.entries.forEach { period ->
                PeriodOption(
                    period = period,
                    isSelected = period == selected,
                    onSelect = { onSelect(period) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PeriodOption(
    period: StatisticsPeriod,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(period.description)
    val color =
        animateColorAsState(
            targetValue =
                if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(LABEL_COLOR_MILLIS),
        )
    Box(
        modifier =
            modifier
                .heightIn(min = 38.dp)
                .clip(THUMB_SHAPE)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = stringResource(period.label),
            style = DailyCommitTheme.typography.action,
            color = { color.value },
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** One of [count] equal segments, at a [position] that can lie between two of them. */
private fun Modifier.slidingSegment(
    count: Int,
    position: State<Float>,
): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth / count.toFloat()
        val placeable = measurable.measure(Constraints.fixed(width.roundToInt(), constraints.maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeRelative((width * position.value).roundToInt(), 0)
        }
    }
