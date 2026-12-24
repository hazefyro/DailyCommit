package dev.fyro.dailycommit.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.RollingText
import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.date_range
import dev.fyro.dailycommit.resources.date_since
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.formatShortDate
import dev.fyro.dailycommit.text.formatShortDateWithYear
import org.jetbrains.compose.resources.stringResource

/** How regular the habit was in a period that the user chooses. */
@Composable
internal fun HabitStatisticsCard(
    habit: Habit,
    statistics: HabitStatistics,
    accentColor: Color,
    onSelectPeriod: (StatisticsPeriod) -> Unit,
) {
    val padding =
        if (DailyCommitTheme.isWide) DailyCommitTokens.Layout.cardPaddingWide else DailyCommitTokens.Layout.cardPadding
    var isChartSeen by remember { mutableStateOf(false) }
    val motion = rememberStatisticsMotion(statistics.period, statistics.bars.size, isChartSeen)

    DetailsCard {
        Column(modifier = Modifier.fillMaxWidth().padding(padding)) {
            StatisticsPeriodSwitch(
                selected = statistics.period,
                onSelect = onSelectPeriod,
                modifier = Modifier.padding(bottom = 20.dp),
            )
            CardTitle(stringResource(statisticsTitle(habit.frequency)))
            StatisticsShare(
                habit = habit,
                statistics = statistics,
                accentColor = accentColor,
                motion = motion,
                modifier = Modifier.padding(top = 14.dp),
            )
            StatisticsTotals(habit = habit, statistics = statistics)
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 18.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                modifier = Modifier.textEntrance(motion),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CardTitle(chartTitle(habit.frequency, statistics.barSize).asString())
                Text(
                    text =
                        stringResource(
                            Res.string.date_range,
                            formatShortDateWithYear(statistics.start).asString(),
                            formatShortDateWithYear(statistics.end).asString(),
                        ),
                    style = DailyCommitTheme.typography.progress,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HabitStatisticsChart(
                statistics = statistics,
                showMissed = habit.frequency == HabitFrequency.Daily,
                accentColor = accentColor,
                motion = motion,
                onSeen = { isChartSeen = true },
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text = text,
        style = DailyCommitTheme.typography.cardTitle,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun StatisticsShare(
    habit: Habit,
    statistics: HabitStatistics,
    accentColor: Color,
    motion: StatisticsMotion,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RollingText(formatPercent(statistics).asString()) { percent ->
            Text(
                text = percent,
                style = DailyCommitTheme.typography.share,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
        Column(modifier = Modifier.weight(1f).textEntrance(motion)) {
            SupportingText(formatShare(statistics, habit.frequency).asString())
            SupportingText(
                stringResource(Res.string.date_since, formatShortDateWithYear(statistics.trackedFrom).asString()),
            )
        }
    }
}

@Composable
private fun SupportingText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = DailyCommitTheme.typography.label,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun StatisticsTotals(
    habit: Habit,
    statistics: HabitStatistics,
) {
    val totals = statisticsTotals(habit, statistics)
    if (totals.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        totals.forEach { (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SupportingText(label.asString(), modifier = Modifier.weight(1f))
                RollingText(value) { shown ->
                    Text(
                        text = shown,
                        style = DailyCommitTheme.typography.total,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
