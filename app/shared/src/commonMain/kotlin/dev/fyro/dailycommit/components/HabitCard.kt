package dev.fyro.dailycommit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.DailyCommitTypography
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.today.TodayHabitItem
import dev.fyro.dailycommit.today.formatTodayAmount
import kotlinx.datetime.LocalDate

@Composable
internal fun HabitCard(
    item: TodayHabitItem,
    today: LocalDate,
    onCommitToday: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    commitButtonLabel: String? = null,
    isDragging: Boolean = false,
) {
    val habit = item.habit
    val darkTheme = DailyCommitTheme.isDark
    val isWide = DailyCommitTheme.isWide
    val accentColor = remember(habit.color, darkTheme) { habit.color.toAccentColor(darkTheme) }
    val amount = remember(habit, item.todayTotal) { formatTodayAmount(habit, item.todayTotal) }
    val stats = remember(item) { habitCardStats(item) }
    val heatmap =
        remember(habit, item.completions, item.trackedSince, today) {
            { weekCount: Int -> habit.heatmap(item.completions, item.trackedSince, today, weekCount) }
        }

    val cardPadding = if (isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding

    OutlinedCard(
        onClick = onOpenDetails,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DailyCommitTokens.Radius.cardWide),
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
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 28.dp else 14.dp),
        ) {
            HabitCardHeader(
                habit = habit,
                subtitle = amount.takeUnless { isWide },
                accentColor = accentColor,
                actionLabel = commitButtonLabel ?: defaultActionLabel(habit.type, item.isCompletedToday),
                actionIcon = defaultActionIcon(habit.type),
                actionContentDescription = defaultActionContentDescription(habit.type, commitButtonLabel),
                isCompletedBoolean = habit.type == HabitType.BOOLEAN && item.isCompletedToday,
                isWide = isWide,
                typeScale = DailyCommitTheme.typography,
                onCommitToday = onCommitToday,
            )
            ContributionGrid(
                heatmap = heatmap,
                accentColor = accentColor,
                showLabels = isWide,
            )
            HabitCardFooter(
                stats = stats,
                accentColor = accentColor,
                amount = amount,
            )
        }
    }
}

@Composable
private fun HabitCardHeader(
    habit: Habit,
    subtitle: String?,
    accentColor: Color,
    actionLabel: String,
    actionIcon: ImageVector,
    actionContentDescription: String?,
    isCompletedBoolean: Boolean,
    isWide: Boolean,
    typeScale: DailyCommitTypography,
    onCommitToday: () -> Unit,
) {
    val titleStyle = if (isWide) typeScale.cardTitleWide else typeScale.cardTitle
    val progressStyle = if (isWide) typeScale.progressWide else typeScale.progress
    val actionStyle = if (isWide) typeScale.actionWide else typeScale.action

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(
            icon = habit.icon,
            accentColor = accentColor,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = habit.name,
                style = titleStyle,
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
        }

        QuickActionButton(
            label = actionLabel,
            icon = actionIcon,
            contentDescription = actionContentDescription,
            isCompletedBoolean = isCompletedBoolean,
            accentColor = accentColor,
            textStyle = actionStyle,
            onClick = onCommitToday,
        )
    }
}

internal fun formatStreakLength(
    length: Int,
    unit: StreakUnit,
): String =
    when (unit) {
        StreakUnit.DAYS -> "${length}d"
        StreakUnit.WEEKS -> "${length}w"
    }

internal fun defaultActionLabel(
    type: HabitType,
    isGoalReachedToday: Boolean,
): String =
    when (type) {
        HabitType.BOOLEAN -> if (isGoalReachedToday) "Done" else "Commit"
        HabitType.COUNT -> "1"
        HabitType.MEASURABLE -> "Log"
    }

internal fun defaultActionContentDescription(
    type: HabitType,
    commitButtonLabel: String?,
): String? =
    if (commitButtonLabel == null && type == HabitType.COUNT) {
        "Add 1"
    } else {
        null
    }

internal fun defaultActionIcon(type: HabitType): ImageVector =
    when (type) {
        HabitType.BOOLEAN -> DailyCommitIcons.Check
        HabitType.COUNT, HabitType.MEASURABLE -> DailyCommitIcons.Plus
    }

@Composable
internal fun QuickActionButton(
    label: String,
    icon: ImageVector,
    contentDescription: String?,
    isCompletedBoolean: Boolean,
    accentColor: Color,
    textStyle: TextStyle,
    onClick: () -> Unit,
) {
    val buttonShape = RoundedCornerShape(DailyCommitTokens.Radius.control)
    val contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    // The same minimum width keeps the short labels "1", "Log" and "Done" aligned between cards.
    val sizeModifier = Modifier.widthIn(min = 82.dp).heightIn(min = DailyCommitTokens.Layout.controlHeight)
    val semanticsModifier =
        if (contentDescription != null) {
            Modifier.semantics { this.contentDescription = contentDescription }
        } else {
            Modifier
        }
    val labelModifier =
        if (contentDescription != null) {
            Modifier.clearAndSetSemantics {}
        } else {
            Modifier
        }

    if (isCompletedBoolean) {
        OutlinedButton(
            onClick = onClick,
            shape = buttonShape,
            border = null,
            colors =
                ButtonDefaults.outlinedButtonColors(
                    containerColor = accentColor.copy(alpha = HABIT_BADGE_ALPHA),
                    contentColor = accentColor,
                ),
            contentPadding = contentPadding,
            modifier = sizeModifier.then(semanticsModifier),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = textStyle, modifier = labelModifier)
        }
    } else {
        Button(
            onClick = onClick,
            shape = buttonShape,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            contentPadding = contentPadding,
            modifier = sizeModifier.then(semanticsModifier),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = textStyle, modifier = labelModifier)
        }
    }
}
