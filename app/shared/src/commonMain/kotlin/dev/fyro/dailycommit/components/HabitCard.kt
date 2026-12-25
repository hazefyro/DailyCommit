package dev.fyro.dailycommit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.DailyCommitTypography
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.quick_action_add_one
import dev.fyro.dailycommit.resources.quick_action_commit
import dev.fyro.dailycommit.resources.quick_action_done
import dev.fyro.dailycommit.resources.quick_action_log
import dev.fyro.dailycommit.resources.quick_action_open_entry
import dev.fyro.dailycommit.resources.streak_length_days
import dev.fyro.dailycommit.resources.streak_length_weeks
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import dev.fyro.dailycommit.today.TodayHabitItem
import dev.fyro.dailycommit.today.formatTodayAmount
import kotlinx.datetime.LocalDate

private const val ACTION_CHANGE_MILLIS = 200

@Composable
internal fun HabitCard(
    item: TodayHabitItem,
    today: LocalDate,
    onCommitToday: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    commitButtonLabel: UiText? = null,
    isDragging: Boolean = false,
) {
    val habit = item.habit
    val darkTheme = DailyCommitTheme.isDark
    val isWide = DailyCommitTheme.isWide
    val accentColor = remember(habit.color, darkTheme) { habit.color.toAccentColor(darkTheme) }
    val amount = remember(habit, item.todayTotal) { formatTodayAmount(habit, item.todayTotal) }?.asString()
    val stats = remember(item) { habitCardStats(item) }
    val heatmap =
        remember(habit, item.totals, today, item.isFullStreakWeek) {
            { weekCount: Int -> habit.heatmap(item.totals, today, weekCount, item.isFullStreakWeek) }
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
                actionLabel = (commitButtonLabel ?: defaultActionLabel(habit.type, item.isActionDone)).asString(),
                actionIcon = defaultActionIcon(habit.type, item.isActionDone),
                actionContentDescription =
                    defaultActionContentDescription(habit.type, commitButtonLabel, item.isActionDone)?.asString(),
                isDone = item.isActionDone,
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
    isDone: Boolean,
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
            isDone = isDone,
            accentColor = accentColor,
            textStyle = actionStyle,
            onClick = onCommitToday,
        )
    }
}

internal fun formatStreakLength(
    length: Int,
    unit: StreakUnit,
): UiText =
    when (unit) {
        StreakUnit.DAYS -> uiTextFor(length, Res.plurals.streak_length_days)
        StreakUnit.WEEKS -> uiTextFor(length, Res.plurals.streak_length_weeks)
    }

internal fun defaultActionLabel(
    type: HabitType,
    isDone: Boolean,
): UiText =
    when {
        type == HabitType.MEASURABLE -> uiText(Res.string.quick_action_log)
        isDone -> uiText(Res.string.quick_action_done)
        type == HabitType.COUNT -> plainText("1")
        else -> uiText(Res.string.quick_action_commit)
    }

internal fun defaultActionContentDescription(
    type: HabitType,
    commitButtonLabel: UiText?,
    isDone: Boolean,
): UiText? =
    if (commitButtonLabel == null && type == HabitType.COUNT) {
        uiText(if (isDone) Res.string.quick_action_open_entry else Res.string.quick_action_add_one)
    } else {
        null
    }

internal fun defaultActionIcon(
    type: HabitType,
    isDone: Boolean,
): ImageVector = if (isDone || type == HabitType.BOOLEAN) DailyCommitIcons.Check else DailyCommitIcons.Plus

private data class ActionFace(
    val label: String,
    val icon: ImageVector,
)

/** Changes smoothly between its two looks: solid for an action, tinted once today is done. */
@Composable
internal fun QuickActionButton(
    label: String,
    icon: ImageVector,
    contentDescription: String?,
    isDone: Boolean,
    accentColor: Color,
    textStyle: TextStyle,
    onClick: () -> Unit,
    alternateLabel: String? = null,
) {
    // In Week a changing button width can wrap the stats and shift all seven days.
    val faceModifier =
        if (alternateLabel == null) {
            Modifier
        } else {
            val measurer = rememberTextMeasurer()
            val width =
                maxOf(
                    measurer.measure(label, textStyle).size.width,
                    measurer.measure(alternateLabel, textStyle).size.width,
                )
            val labelWidth = with(LocalDensity.current) { width.toDp() }
            Modifier.widthIn(min = labelWidth + DailyCommitTokens.IconSize.action + 6.dp)
        }
    val containerColor by animateColorAsState(
        targetValue = if (isDone) accentColor.copy(alpha = HABIT_BADGE_ALPHA) else accentColor,
        animationSpec = tween(ACTION_CHANGE_MILLIS),
    )
    val contentColor by animateColorAsState(
        targetValue = if (isDone) accentColor else MaterialTheme.colorScheme.onPrimary,
        animationSpec = tween(ACTION_CHANGE_MILLIS),
    )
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

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        // The same minimum width keeps the short labels "1", "Log" and "Done" aligned between cards.
        modifier =
            Modifier
                .widthIn(min = 82.dp)
                .heightIn(min = DailyCommitTokens.Layout.controlHeight)
                .then(semanticsModifier),
    ) {
        AnimatedContent(
            targetState = ActionFace(label, icon),
            modifier = faceModifier,
            transitionSpec = {
                val enter = fadeIn(tween(ACTION_CHANGE_MILLIS)) + scaleIn(tween(ACTION_CHANGE_MILLIS), 0.8f)
                (enter togetherWith fadeOut(tween(ACTION_CHANGE_MILLIS / 2)))
                    .using(SizeTransform(clip = false) { _, _ -> tween(ACTION_CHANGE_MILLIS) })
            },
            contentAlignment = Alignment.Center,
        ) { face ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = face.icon,
                    contentDescription = null,
                    modifier = Modifier.size(DailyCommitTokens.IconSize.action),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = face.label, style = textStyle, modifier = labelModifier)
            }
        }
    }
}
