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
import dev.fyro.dailycommit.today.TodayHabitItem

internal enum class HabitCardStatKind {
    STREAK,
    THIS_WEEK,
    THIS_MONTH,
    BEST,
}

internal data class HabitCardStat(
    val kind: HabitCardStatKind,
    val value: String,
    val label: String,
    val description: String = "$value $label",
)

internal fun habitCardStats(item: TodayHabitItem): List<HabitCardStat> =
    buildList {
        val streak = item.streak
        if (streak != null) add(streakStat(HabitCardStatKind.STREAK, streak.current, streak, "streak"))
        when (val frequency = item.habit.frequency) {
            HabitFrequency.Daily -> {}

            is HabitFrequency.Weekly -> {
                add(
                    HabitCardStat(
                        HabitCardStatKind.THIS_WEEK,
                        "${item.completedThisWeek} / ${frequency.times}",
                        "this week",
                    ),
                )
            }

            HabitFrequency.None -> {
                val times = if (item.completedThisMonth == 1) "time this month" else "times this month"
                add(HabitCardStat(HabitCardStatKind.THIS_MONTH, item.completedThisMonth.toString(), times))
            }
        }
        if (streak != null) add(streakStat(HabitCardStatKind.BEST, streak.longest, streak, "best"))
    }

private fun streakStat(
    kind: HabitCardStatKind,
    length: Int,
    streak: HabitStreak,
    label: String,
): HabitCardStat {
    val unit = if (streak.unit == StreakUnit.DAYS) "day" else "week"
    val plural = if (length == 1) "" else "s"
    val description =
        if (kind == HabitCardStatKind.BEST) "Best streak: $length $unit$plural" else "$length $unit streak"
    return HabitCardStat(kind, formatStreakLength(length, streak.unit), label, description)
}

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

    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = stat.description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = stat.kind.icon,
            contentDescription = null,
            tint = if (stat.kind == HabitCardStatKind.BEST) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
            modifier = Modifier.size(if (isWide) 16.dp else 14.dp),
        )
        RollingText(stat.value) { value ->
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Text(
            text = stat.label,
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
