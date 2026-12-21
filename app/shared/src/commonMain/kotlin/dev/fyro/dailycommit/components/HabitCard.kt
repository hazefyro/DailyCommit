package dev.fyro.dailycommit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.progressByDate
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate

@Composable
fun HabitCard(
    habit: Habit,
    completions: List<HabitCompletion>,
    today: LocalDate,
    onCommitToday: () -> Unit,
    onOpenCommitDialog: () -> Unit,
    modifier: Modifier = Modifier,
    weeks: Int = 20,
    commitButtonLabel: String? = null,
) {
    val darkTheme = DailyCommitTheme.isDark
    val isWide = DailyCommitTheme.isWide
    val typeScale = DailyCommitTheme.typography
    val accentColor = remember(habit.color, darkTheme) { habit.color.toAccentColor(darkTheme) }
    val dailyTotals = remember(habit, completions) { habit.dailyTotals(completions) }
    val progressByDate = remember(habit, completions) { habit.progressByDate(completions) }
    val streak = remember(habit, completions, today) { habit.calculateStreak(completions, today) }

    val todayTotal = dailyTotals[today] ?: Fixed.ZERO
    val isGoalReachedToday = habit.isGoalMet(todayTotal)

    val subtitle =
        remember(habit, todayTotal, isGoalReachedToday) {
            buildTodaySubtitle(habit, todayTotal, isGoalReachedToday)
        }

    val actionLabel = commitButtonLabel ?: defaultActionLabel(habit.type, isGoalReachedToday)
    val actionIcon = defaultActionIcon(habit.type)
    val actionContentDescription = defaultActionContentDescription(habit.type, commitButtonLabel)

    val cardRadius = if (isWide) DailyCommitTokens.Radius.cardWide else DailyCommitTokens.Radius.card
    val cardPadding = if (isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding

    OutlinedCard(
        onClick = onOpenCommitDialog,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cardRadius),
        border = BorderStroke(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HabitCardHeader(
                habit = habit,
                subtitle = subtitle,
                accentColor = accentColor,
                actionLabel = actionLabel,
                actionIcon = actionIcon,
                actionContentDescription = actionContentDescription,
                isCompletedBoolean = habit.type == HabitType.BOOLEAN && isGoalReachedToday,
                isWide = isWide,
                typeScale = typeScale,
                onCommitToday = onCommitToday,
            )

            if (streak != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StreakBadge(
                        label = "Streak: ${formatStreakLength(streak.current, streak.unit)}",
                        icon = DailyCommitIcons.Flame,
                        highlighted = streak.current > 0,
                        accentColor = accentColor,
                    )
                    StreakBadge(
                        label = "Best: ${formatStreakLength(streak.longest, streak.unit)}",
                        icon = DailyCommitIcons.Trophy,
                        highlighted = false,
                        accentColor = accentColor,
                    )
                }
            }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(
                            state = rememberScrollState(),
                            reverseScrolling = true,
                        ),
            ) {
                ContributionGrid(
                    progressByDate = progressByDate,
                    accentColor = accentColor,
                    endDate = today,
                    weeks = weeks,
                )
            }
        }
    }
}

@Composable
private fun HabitCardHeader(
    habit: Habit,
    subtitle: String,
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
            Text(
                text = subtitle,
                style = progressStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            border = BorderStroke(DailyCommitTokens.Layout.borderWidth, accentColor.copy(alpha = 0.35f)),
            colors =
                ButtonDefaults.outlinedButtonColors(
                    containerColor = accentColor.copy(alpha = HABIT_BADGE_ALPHA),
                    contentColor = accentColor,
                ),
            contentPadding = contentPadding,
            modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight).then(semanticsModifier),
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
            modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight).then(semanticsModifier),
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

@Composable
private fun StreakBadge(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    accentColor: Color,
) {
    val containerColor =
        if (highlighted) {
            accentColor.copy(alpha = HABIT_BADGE_ALPHA)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    val textColor =
        if (highlighted) {
            accentColor
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = DailyCommitTheme.typography.progress,
                color = textColor,
            )
        }
    }
}

private fun buildTodaySubtitle(
    habit: Habit,
    todayTotal: Fixed,
    isGoalReachedToday: Boolean,
): String {
    val unitSuffix = habit.unit?.let { " $it" }.orEmpty()
    return when (habit.type) {
        HabitType.BOOLEAN -> {
            val status = if (isGoalReachedToday) "Committed today" else "Not committed yet"
            habit.description?.let { "$status ($it)" } ?: status
        }

        HabitType.COUNT, HabitType.MEASURABLE -> {
            if (habit.targetValue > Fixed.ZERO) {
                "$todayTotal / ${habit.targetValue}$unitSuffix today"
            } else {
                "$todayTotal$unitSuffix today"
            }
        }
    }
}
