package dev.fyro.dailycommit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.amount_of_goal
import dev.fyro.dailycommit.resources.card_stat_best
import dev.fyro.dailycommit.resources.card_stat_streak
import dev.fyro.dailycommit.resources.card_stat_this_week
import dev.fyro.dailycommit.resources.card_stat_times_this_month
import dev.fyro.dailycommit.resources.days_of_weekly_goal
import dev.fyro.dailycommit.resources.streak_best_days
import dev.fyro.dailycommit.resources.streak_best_weeks
import dev.fyro.dailycommit.resources.streak_days
import dev.fyro.dailycommit.resources.streak_weeks
import dev.fyro.dailycommit.resources.times_this_month
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import dev.fyro.dailycommit.today.TodayHabitItem

internal enum class HabitCardStatKind {
    STREAK,
    THIS_WEEK,
    THIS_MONTH,
    BEST,
}

internal data class HabitCardStat(
    val kind: HabitCardStatKind,
    val value: UiText,
    /** Follows the value. */
    val label: UiText,
    /** Both of them as one text for screen readers. */
    val description: UiText,
)

internal fun habitCardStats(item: TodayHabitItem): List<HabitCardStat> =
    buildList {
        val streak = item.streak
        if (streak != null) add(streakStat(streak))
        when (val frequency = item.habit.frequency) {
            HabitFrequency.Daily -> {}

            is HabitFrequency.Weekly -> {
                val days = item.completedThisWeek
                add(
                    HabitCardStat(
                        kind = HabitCardStatKind.THIS_WEEK,
                        value = uiText(Res.string.amount_of_goal, days, frequency.times),
                        label = uiText(Res.string.card_stat_this_week),
                        description = uiText(Res.string.days_of_weekly_goal, days, frequency.times),
                    ),
                )
            }

            HabitFrequency.None -> {
                val times = item.completedThisMonth
                add(
                    HabitCardStat(
                        kind = HabitCardStatKind.THIS_MONTH,
                        value = plainText(times.toString()),
                        label = uiTextFor(times, Res.plurals.card_stat_times_this_month),
                        description = uiTextFor(times, Res.plurals.times_this_month),
                    ),
                )
            }
        }
        if (streak != null) add(bestStreakStat(streak))
    }

private fun streakStat(streak: HabitStreak) =
    HabitCardStat(
        kind = HabitCardStatKind.STREAK,
        value = formatStreakLength(streak.current, streak.unit),
        label = uiText(Res.string.card_stat_streak),
        description =
            uiTextFor(
                streak.current,
                if (streak.unit == StreakUnit.DAYS) Res.plurals.streak_days else Res.plurals.streak_weeks,
            ),
    )

private fun bestStreakStat(streak: HabitStreak) =
    HabitCardStat(
        kind = HabitCardStatKind.BEST,
        value = formatStreakLength(streak.longest, streak.unit),
        label = uiText(Res.string.card_stat_best),
        description =
            uiTextFor(
                streak.longest,
                if (streak.unit == StreakUnit.DAYS) Res.plurals.streak_best_days else Res.plurals.streak_best_weeks,
            ),
    )

/** Stats below the grid. On wide cards today's amount closes the row. */
@Composable
internal fun HabitCardFooter(
    stats: List<HabitCardStat>,
    accentColor: Color,
    amount: String?,
    modifier: Modifier = Modifier,
) {
    if (DailyCommitTheme.isWide) {
        Row(
            modifier = modifier.fillMaxWidth().heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                stats.forEach { HabitCardStatLabel(it, accentColor) }
            }
            if (amount != null) {
                Text(
                    text = amount,
                    style = DailyCommitTheme.typography.progressWide,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    } else {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            stats.forEach { HabitCardStatLabel(it, accentColor) }
        }
    }
}

@Composable
private fun HabitCardStatLabel(
    stat: HabitCardStat,
    accentColor: Color,
) {
    val isWide = DailyCommitTheme.isWide
    val typeScale = DailyCommitTheme.typography
    val valueStyle = if (isWide) typeScale.dateWide else typeScale.progress
    val description = stat.description.asString()

    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = stat.kind.icon,
            contentDescription = null,
            tint = if (stat.kind == HabitCardStatKind.BEST) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
            modifier = Modifier.size(if (isWide) 16.dp else 14.dp),
        )
        RollingText(stat.value.asString()) { value ->
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Text(
            text = stat.label.asString(),
            style = typeScale.label.copy(fontSize = valueStyle.fontSize, lineHeight = valueStyle.lineHeight),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private val HabitCardStatKind.icon: ImageVector
    get() =
        when (this) {
            HabitCardStatKind.STREAK -> DailyCommitIcons.Flame
            HabitCardStatKind.BEST -> DailyCommitIcons.Trophy
            HabitCardStatKind.THIS_WEEK, HabitCardStatKind.THIS_MONTH -> DailyCommitIcons.CalendarCheck
        }
