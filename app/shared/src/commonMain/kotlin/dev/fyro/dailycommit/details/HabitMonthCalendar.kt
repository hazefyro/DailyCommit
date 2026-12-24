package dev.fyro.dailycommit.details

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.inert
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.details_next_month
import dev.fyro.dailycommit.resources.details_open_entry
import dev.fyro.dailycommit.resources.details_previous_month
import dev.fyro.dailycommit.resources.legend_complete
import dev.fyro.dailycommit.resources.legend_missed
import dev.fyro.dailycommit.resources.legend_partial
import dev.fyro.dailycommit.resources.legend_today
import dev.fyro.dailycommit.text.KnownTexts
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.formatMonth
import dev.fyro.dailycommit.text.label
import dev.fyro.dailycommit.text.readTexts
import dev.fyro.dailycommit.text.shortLabel
import dev.fyro.dailycommit.text.using
import dev.fyro.dailycommit.today.DAY_STATUS_TEXTS
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource

private const val DAYS_IN_WEEK = 7
private const val MONTH_CHANGE_MILLIS = 200
private val DAY_CELL_HEIGHT = 46.dp
private val DAY_CELL_GAP = 6.dp
private val TODAY_RING_WIDTH = 2.dp
private val TODAY_RING_GAP = 2.dp

@Composable
internal fun HabitMonthCard(
    uiState: HabitDetailsUiState,
    accentColor: Color,
    onShowPreviousMonth: () -> Unit,
    onShowNextMonth: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    val padding =
        if (DailyCommitTheme.isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding

    DetailsCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(padding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MonthHeader(
                title = formatMonth(uiState.month).asString(),
                canShowNextMonth = uiState.canShowNextMonth,
                onShowPreviousMonth = onShowPreviousMonth,
                onShowNextMonth = onShowNextMonth,
            )
            Column {
                WeekdayLabels()
                MonthTransition(MonthPage(uiState.month, uiState.days)) { page ->
                    MonthGrid(days = page.days, accentColor = accentColor, onOpenDay = onOpenDay)
                }
            }
            MonthLegend(
                showPartial = uiState.habit.hasDailyAmount,
                showMissed = uiState.habit.frequency == HabitFrequency.Daily,
                accentColor = accentColor,
            )
        }
    }
}

private data class MonthPage(
    val month: YearMonth,
    val days: List<HabitDayState>,
)

/** A later month comes in from the right and an earlier one from the left. A change of days stays in place. */
@Composable
private fun MonthTransition(
    page: MonthPage,
    content: @Composable (MonthPage) -> Unit,
) {
    AnimatedContent(
        targetState = page,
        contentKey = { it.month },
        transitionSpec = {
            val side = if (targetState.month > initialState.month) 1 else -1
            slideInHorizontally(tween(MONTH_CHANGE_MILLIS)) { it * side }
                .togetherWith(slideOutHorizontally(tween(MONTH_CHANGE_MILLIS)) { -it * side })
                .using(SizeTransform { _, _ -> tween(MONTH_CHANGE_MILLIS) })
        },
    ) { shown ->
        Box(modifier = Modifier.inert(shown.month != page.month)) { content(shown) }
    }
}

@Composable
private fun MonthHeader(
    title: String,
    canShowNextMonth: Boolean,
    onShowPreviousMonth: () -> Unit,
    onShowNextMonth: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = DailyCommitTheme.typography.cardTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier.weight(1f).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
        )
        MonthButton(
            icon = DailyCommitIcons.ChevronLeft,
            label = stringResource(Res.string.details_previous_month),
            enabled = true,
            onClick = onShowPreviousMonth,
        )
        MonthButton(
            icon = DailyCommitIcons.ChevronRight,
            label = stringResource(Res.string.details_next_month),
            enabled = canShowNextMonth,
            onClick = onShowNextMonth,
        )
    }
}

@Composable
private fun MonthButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = MaterialTheme.colorScheme.outline,
            ),
        modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}

@Composable
private fun WeekdayLabels() {
    val labelStyle = DailyCommitTheme.typography.progress

    Row(
        // Every day already reads out its weekday.
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp + DAY_CELL_GAP).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(DAY_CELL_GAP),
    ) {
        DayOfWeek.entries.forEach { dayOfWeek ->
            Text(
                text = stringResource(dayOfWeek.shortLabel),
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = 8.sp,
                        maxFontSize = labelStyle.fontSize,
                        stepSize = 0.5.sp,
                    ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthGrid(
    days: List<HabitDayState>,
    accentColor: Color,
    onOpenDay: (LocalDate) -> Unit,
) {
    val leadingBlanks =
        days
            .first()
            .date.dayOfWeek.isoDayNumber - 1
    val cells = List<HabitDayState?>(leadingBlanks) { null } + days
    val texts =
        readTexts(
            DayOfWeek.entries.map { it.label } +
                days
                    .first()
                    .date.month.label +
                DAY_STATUS_TEXTS +
                Res.string.details_open_entry,
        )

    Column(verticalArrangement = Arrangement.spacedBy(DAY_CELL_GAP)) {
        cells.chunked(DAYS_IN_WEEK).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DAY_CELL_GAP),
            ) {
                repeat(DAYS_IN_WEEK) { index ->
                    val day = week.getOrNull(index)
                    if (day == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        MonthDayCell(
                            day = day,
                            texts = texts,
                            accentColor = accentColor,
                            onClick = { onOpenDay(day.date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDayCell(
    day: HabitDayState,
    texts: KnownTexts,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = formatDayDescription(day).using(texts).asString()
    val outerShape = RoundedCornerShape(10.dp)
    val innerShape = if (day.isToday) RoundedCornerShape(6.dp) else outerShape
    val textColor =
        when (day.status) {
            DayStatus.COMPLETE -> MaterialTheme.colorScheme.onPrimary
            DayStatus.PARTIAL -> accentColor
            DayStatus.MISSED, DayStatus.REST -> MaterialTheme.colorScheme.onSurface
            DayStatus.FUTURE -> MaterialTheme.colorScheme.outline
        }

    Box(
        modifier =
            modifier
                .height(DAY_CELL_HEIGHT)
                .clip(outerShape)
                .then(
                    if (day.status == DayStatus.FUTURE) {
                        Modifier
                    } else {
                        Modifier
                            .clickable(
                                onClickLabel = texts[Res.string.details_open_entry],
                                role = Role.Button,
                                onClick = onClick,
                            )
                    },
                ).semantics { contentDescription = description }
                .then(
                    if (day.isToday) {
                        Modifier
                            .border(TODAY_RING_WIDTH, accentColor, outerShape)
                            .padding(TODAY_RING_WIDTH + TODAY_RING_GAP)
                    } else {
                        Modifier
                    },
                ).clip(innerShape)
                .background(dayBackground(day.status, accentColor)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.date.day.toString(),
            style = DailyCommitTheme.typography.calendarDay,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (day.status == DayStatus.PARTIAL) {
            PartialDayBar(
                progress = day.progress.toFloat(),
                accentColor = accentColor,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (day.isToday) 3.dp else 7.dp),
            )
        }
    }
}

@Composable
private fun dayBackground(
    status: DayStatus,
    accentColor: Color,
): Color =
    when (status) {
        DayStatus.COMPLETE -> accentColor
        DayStatus.PARTIAL -> accentColor.copy(alpha = DailyCommitTokens.Opacity.PARTIAL_DAY_TINT)
        DayStatus.MISSED -> MaterialTheme.colorScheme.surfaceContainerHigh
        DayStatus.REST, DayStatus.FUTURE -> Color.Transparent
    }

@Composable
private fun PartialDayBar(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier =
            modifier
                .fillMaxWidth(0.5f)
                .height(3.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(progress.coerceIn(0.15f, 1f))
                    .height(3.dp)
                    .clip(shape)
                    .background(accentColor),
        )
    }
}

@Composable
private fun MonthLegend(
    showPartial: Boolean,
    showMissed: Boolean,
    accentColor: Color,
) {
    FlowRow(
        // The state of every day is part of its description.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LegendItem(stringResource(Res.string.legend_complete)) { Box(Modifier.fillMaxSize().background(accentColor)) }
        if (showPartial) {
            LegendItem(stringResource(Res.string.legend_partial)) {
                Box(
                    modifier = Modifier.fillMaxSize().background(dayBackground(DayStatus.PARTIAL, accentColor)),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Box(Modifier.fillMaxWidth(0.6f).height(3.dp).background(accentColor))
                }
            }
        }
        if (showMissed) {
            LegendItem(stringResource(Res.string.legend_missed)) {
                Box(Modifier.fillMaxSize().background(dayBackground(DayStatus.MISSED, accentColor)))
            }
        }
        LegendItem(stringResource(Res.string.legend_today)) {
            Box(Modifier.fillMaxSize().border(1.5.dp, accentColor, LEGEND_SHAPE))
        }
    }
}

private val LEGEND_SHAPE = RoundedCornerShape(3.dp)

@Composable
private fun LegendItem(
    label: String,
    swatch: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(12.dp).clip(LEGEND_SHAPE)) { swatch() }
        Text(
            text = label,
            style = DailyCommitTheme.typography.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
