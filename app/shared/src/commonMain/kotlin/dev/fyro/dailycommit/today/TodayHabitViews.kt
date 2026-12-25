package dev.fyro.dailycommit.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.GridMotion
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.QuickActionButton
import dev.fyro.dailycommit.components.RollingText
import dev.fyro.dailycommit.components.defaultActionContentDescription
import dev.fyro.dailycommit.components.defaultActionIcon
import dev.fyro.dailycommit.components.defaultActionLabel
import dev.fyro.dailycommit.components.popOnNewEntry
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.day_description_habit
import dev.fyro.dailycommit.resources.today_week_complete
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.shortLabel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WeekHeaderRow(
    weekDates: List<LocalDate>,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val isWide = DailyCommitTheme.isWide
    val horizontalInset =
        if (isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalInset),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        weekDates.forEach { date ->
            val isToday = date == today
            val labelColor =
                if (isToday) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(date.dayOfWeek.shortLabel),
                    style = DailyCommitTheme.typography.label,
                    color = labelColor,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                )
                Text(
                    text = date.day.toString(),
                    style = DailyCommitTheme.typography.calendarDay,
                    color = labelColor,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
internal fun WeekHabitCard(
    item: TodayHabitItem,
    onQuickAction: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    summaryModifier: Modifier = Modifier,
    isDragging: Boolean = false,
) {
    val darkTheme = DailyCommitTheme.isDark
    val isWide = DailyCommitTheme.isWide
    val accentColor = remember(item.habit.color, darkTheme) { item.habit.color.toAccentColor(darkTheme) }
    val cardRadius = if (isWide) DailyCommitTokens.Radius.cardWide else DailyCommitTokens.Radius.card
    val cardPadding = if (isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding
    val complete = item.isWeekComplete
    val weekState = if (complete) stringResource(Res.string.today_week_complete) else null
    val today = item.weekDays.indexOfFirst { it.isToday }
    val duration = weekMotion.durationMillis
    // A row entering composition or starting a new day already shows its final state.
    val clock =
        key(item.weekDays.first().date, today) {
            animateFloatAsState(
                targetValue = if (complete) duration.toFloat() else 0f,
                animationSpec = if (complete) tween(duration, easing = LinearEasing) else snap(),
            )
        }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardRadius),
        border =
            BorderStroke(
                width = if (isDragging) 1.5.dp else DailyCommitTokens.Layout.borderWidth,
                color = if (isDragging) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant,
            ),
        colors =
            CardDefaults.outlinedCardColors(
                containerColor =
                    if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HabitSummaryRowContent(
                item = item,
                accentColor = accentColor,
                onQuickAction = onQuickAction,
                weekClock = clock,
                modifier =
                    summaryModifier
                        .semantics { if (weekState != null) stateDescription = weekState }
                        .clip(RoundedCornerShape(DailyCommitTokens.Radius.control))
                        .clickable(role = Role.Button, onClick = onOpenDetails),
            )

            WeekDayRow(item, today, clock, accentColor, onOpenDay)
        }
    }
}

private val weekMotion = GridMotion(before = 0.0, after = 1.0, reachesWeeklyGoal = true)

@Composable
private fun WeekDayRow(
    item: TodayHabitItem,
    today: Int,
    clock: State<Float>,
    accentColor: Color,
    onOpenDay: (LocalDate) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item.weekDays.forEachIndexed { index, day ->
            WeekDayCell(
                day = day,
                habitName = item.habit.name,
                accentColor = accentColor,
                onClick = { onOpenDay(day.date) },
                modifier =
                    Modifier.weight(1f).graphicsLayer {
                        val scale = weekMotion.cellScale(0, index - today, clock.value)
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
internal fun CompactHabitRow(
    item: TodayHabitItem,
    onQuickAction: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false,
) {
    val darkTheme = DailyCommitTheme.isDark
    val isWide = DailyCommitTheme.isWide
    val accentColor = remember(item.habit.color, darkTheme) { item.habit.color.toAccentColor(darkTheme) }
    val cardRadius = if (isWide) DailyCommitTokens.Radius.cardWide else DailyCommitTokens.Radius.card
    val cardPadding = if (isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding

    OutlinedCard(
        onClick = onOpenDetails,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardRadius),
        border =
            BorderStroke(
                width = if (isDragging) 1.5.dp else DailyCommitTokens.Layout.borderWidth,
                color = if (isDragging) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant,
            ),
        colors =
            CardDefaults.outlinedCardColors(
                containerColor =
                    if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
            ),
    ) {
        HabitSummaryRowContent(
            item = item,
            accentColor = accentColor,
            onQuickAction = onQuickAction,
            modifier = Modifier.padding(cardPadding),
        )
    }
}

/** Runs the quick action of a habit, with a light tick when it saves an entry. */
@Composable
internal fun quickAction(
    today: LocalDate,
    onQuickAction: (Habit) -> Unit,
    onOpenDay: (Habit, LocalDate) -> Unit,
): (TodayHabitItem) -> Unit {
    val haptics = LocalHapticFeedback.current
    return { item ->
        if (item.quickActionSavesEntry) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (item.isCountGoalMet) onOpenDay(item.habit, today) else onQuickAction(item.habit)
    }
}

@Composable
private fun HabitSummaryRowContent(
    item: TodayHabitItem,
    accentColor: Color,
    onQuickAction: () -> Unit,
    modifier: Modifier = Modifier,
    weekClock: State<Float>? = null,
) {
    val isWide = DailyCommitTheme.isWide
    val typeScale = DailyCommitTheme.typography
    val titleStyle = if (isWide) typeScale.cardTitleWide else typeScale.cardTitle
    val progressStyle = if (isWide) typeScale.progressWide else typeScale.progress
    val actionStyle = if (isWide) typeScale.actionWide else typeScale.action

    val customLabel = formatQuickActionLabel(item.habit, item.isActionDone, wide = isWide)
    val actionLabel = (customLabel ?: defaultActionLabel(item.habit.type, item.isActionDone)).asString()
    val actionIcon = defaultActionIcon(item.habit.type, item.isActionDone)
    val actionContentDescription =
        defaultActionContentDescription(item.habit.type, customLabel, item.isActionDone)?.asString()
    val subtitle = remember(item) { formatHabitSubtitle(item) }?.asString()
    val inWeek = weekClock != null
    val periodStats = remember(item, inWeek) { habitPeriodStats(item, includeZeroStreak = inWeek) }
    val alternateLabel =
        if (inWeek && item.habit.type != HabitType.MEASURABLE) {
            val other = formatQuickActionLabel(item.habit, !item.isActionDone, wide = isWide)
            (other ?: defaultActionLabel(item.habit.type, !item.isActionDone)).asString()
        } else {
            null
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            HabitIconBadge(icon = item.habit.icon, accentColor = accentColor)
            if (weekClock != null && item.isWeekComplete) {
                Icon(
                    imageVector = DailyCommitIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp)
                            .size(18.dp)
                            .graphicsLayer {
                                val progress = weekMotion.goalColumnFraction(weekClock.value)
                                scaleX = progress
                                scaleY = progress
                            }.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                            .padding(1.5.dp)
                            .background(accentColor, CircleShape)
                            .padding(2.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.habit.name,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = progressStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (periodStats.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    periodStats.forEach { stat ->
                        val description = stat.description.asString()
                        Row(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
                            val color = MaterialTheme.colorScheme.onSurfaceVariant
                            RollingText(stat.value.asString()) { value ->
                                Text(text = value, style = progressStyle, color = color)
                            }
                            Text(text = " ${stat.label.asString()}", style = progressStyle, color = color)
                        }
                    }
                }
            }
        }

        QuickActionButton(
            label = actionLabel,
            alternateLabel = alternateLabel,
            icon = actionIcon,
            contentDescription = actionContentDescription,
            isDone = item.isActionDone,
            accentColor = accentColor,
            textStyle = actionStyle,
            onClick = onQuickAction,
        )
    }
}

@Composable
private fun WeekDayCell(
    day: HabitDayState,
    habitName: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outerShape = RoundedCornerShape(10.dp)
    val innerShape = RoundedCornerShape(8.dp)
    val isInteractive = day.status != DayStatus.FUTURE
    val cellDescription =
        stringResource(
            Res.string.day_description_habit,
            habitName,
            stringResource(day.date.dayOfWeek.shortLabel),
            day.date.day,
            dayStatusText(day).asString(),
        )

    val todayRing =
        if (day.isToday) {
            Modifier.border(width = 1.5.dp, color = accentColor, shape = outerShape)
        } else {
            Modifier
        }

    val interactiveModifier =
        if (isInteractive) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }

    Box(
        modifier =
            modifier
                .height(DailyCommitTokens.Layout.controlHeight)
                .clip(outerShape)
                .then(todayRing)
                .then(interactiveModifier)
                .semantics { contentDescription = cellDescription }
                .padding(if (day.isToday) 2.5.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        val popModifier = Modifier.popOnNewEntry(day.date, day.progress)
        when (day.status) {
            DayStatus.COMPLETE -> {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .then(popModifier)
                            .clip(innerShape)
                            .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = DailyCommitIcons.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(DailyCommitTokens.IconSize.action),
                    )
                }
            }

            DayStatus.PARTIAL -> {
                PartialDayCellContent(
                    day = day,
                    accentColor = accentColor,
                    shape = innerShape,
                    modifier = Modifier.matchParentSize().then(popModifier),
                )
            }

            DayStatus.MISSED, DayStatus.REST -> {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .clip(innerShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.status == DayStatus.MISSED) {
                        Icon(
                            imageVector = DailyCommitIcons.Minus,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            DayStatus.FUTURE -> {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .clip(innerShape)
                            .border(
                                width = DailyCommitTokens.Layout.borderWidth,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = innerShape,
                            ),
                )
            }
        }
    }
}

@Composable
private fun PartialDayCellContent(
    day: HabitDayState,
    accentColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    val borderModifier =
        if (day.isToday) {
            Modifier
        } else {
            Modifier.border(
                width = DailyCommitTokens.Layout.borderWidth,
                color = accentColor.copy(alpha = 0.35f),
                shape = shape,
            )
        }

    Column(
        modifier =
            modifier
                .clip(shape)
                .background(accentColor.copy(alpha = DailyCommitTokens.Opacity.PARTIAL_DAY_TINT))
                .then(borderModifier)
                .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = day.total.toString(),
            style = DailyCommitTheme.typography.progress,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )

        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.75f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(day.progress.toFloat().coerceIn(0.1f, 1f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor),
            )
        }
    }
}
