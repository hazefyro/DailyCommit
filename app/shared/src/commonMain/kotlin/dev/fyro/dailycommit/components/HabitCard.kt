package dev.fyro.dailycommit.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.progressByDate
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
    val darkTheme = isSystemInDarkTheme()
    val accentColor = remember(habit.color, darkTheme) { habit.color.toAccentColor(darkTheme) }
    val dailyTotals = remember(habit, completions) { habit.dailyTotals(completions) }
    val progressByDate = remember(habit, completions) { habit.progressByDate(completions) }
    val streak = remember(habit, completions, today) { habit.calculateStreak(completions, today) }

    val todayTotal = dailyTotals[today] ?: 0.0
    val isGoalReachedToday = habit.isGoalMet(todayTotal)

    val subtitle =
        remember(habit, todayTotal, isGoalReachedToday) {
            buildTodaySubtitle(habit, todayTotal, isGoalReachedToday)
        }

    val actionLabel =
        commitButtonLabel ?: when (habit.type) {
            HabitType.BOOLEAN -> if (isGoalReachedToday) "Done" else "Commit"
            HabitType.COUNT -> "+1"
            HabitType.MEASURABLE -> "Log"
        }

    OutlinedCard(
        onClick = onOpenCommitDialog,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (habit.type == HabitType.BOOLEAN && isGoalReachedToday) {
                    OutlinedButton(
                        onClick = onCommitToday,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(text = actionLabel)
                    }
                } else {
                    Button(
                        onClick = onCommitToday,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StreakBadge(
                    label = "Streak: ${streak.current}d",
                    highlighted = streak.current > 0,
                    accentColor = accentColor,
                )
                StreakBadge(
                    label = "Best: ${streak.longest}d",
                    highlighted = false,
                    accentColor = accentColor,
                )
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
private fun StreakBadge(
    label: String,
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

private fun buildTodaySubtitle(
    habit: Habit,
    todayTotal: Double,
    isGoalReachedToday: Boolean,
): String {
    val unitSuffix = habit.unit?.let { " $it" }.orEmpty()
    return when (habit.type) {
        HabitType.BOOLEAN -> {
            val status = if (isGoalReachedToday) "Committed today" else "Not committed yet"
            habit.description?.let { "$status ($it)" } ?: status
        }

        HabitType.COUNT, HabitType.MEASURABLE -> {
            val formattedToday = formatNumber(todayTotal)
            if (habit.targetValue > 0.0) {
                "$formattedToday / ${formatNumber(habit.targetValue)}$unitSuffix today"
            } else {
                "$formattedToday$unitSuffix today"
            }
        }
    }
}

private fun formatNumber(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else value.toString()
}
