package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsBar
import dev.fyro.dailycommit.domain.StatisticsBarSize
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.date_quarter
import dev.fyro.dailycommit.resources.date_quarter_short
import dev.fyro.dailycommit.resources.date_range_spoken
import dev.fyro.dailycommit.resources.statistics_30_days
import dev.fyro.dailycommit.resources.statistics_30_days_spoken
import dev.fyro.dailycommit.resources.statistics_90_days
import dev.fyro.dailycommit.resources.statistics_90_days_spoken
import dev.fyro.dailycommit.resources.statistics_all
import dev.fyro.dailycommit.resources.statistics_all_spoken
import dev.fyro.dailycommit.resources.statistics_bar
import dev.fyro.dailycommit.resources.statistics_chart_active_by_month
import dev.fyro.dailycommit.resources.statistics_chart_active_by_quarter
import dev.fyro.dailycommit.resources.statistics_chart_active_by_year
import dev.fyro.dailycommit.resources.statistics_chart_active_per_days
import dev.fyro.dailycommit.resources.statistics_chart_done_by_month
import dev.fyro.dailycommit.resources.statistics_chart_done_by_quarter
import dev.fyro.dailycommit.resources.statistics_chart_done_by_year
import dev.fyro.dailycommit.resources.statistics_chart_done_per_days
import dev.fyro.dailycommit.resources.statistics_days
import dev.fyro.dailycommit.resources.statistics_days_done
import dev.fyro.dailycommit.resources.statistics_no_days
import dev.fyro.dailycommit.resources.statistics_no_percent
import dev.fyro.dailycommit.resources.statistics_no_weeks
import dev.fyro.dailycommit.resources.statistics_percent
import dev.fyro.dailycommit.resources.statistics_title_daily
import dev.fyro.dailycommit.resources.statistics_title_no_goal
import dev.fyro.dailycommit.resources.statistics_title_weekly
import dev.fyro.dailycommit.resources.statistics_total
import dev.fyro.dailycommit.resources.statistics_weeks
import dev.fyro.dailycommit.resources.statistics_year
import dev.fyro.dailycommit.resources.statistics_year_spoken
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.formatMonth
import dev.fyro.dailycommit.text.formatShortDate
import dev.fyro.dailycommit.text.label
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.shortLabel
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth
import org.jetbrains.compose.resources.StringResource

internal val StatisticsPeriod.label: StringResource
    get() =
        when (this) {
            StatisticsPeriod.LAST_30_DAYS -> Res.string.statistics_30_days
            StatisticsPeriod.LAST_90_DAYS -> Res.string.statistics_90_days
            StatisticsPeriod.LAST_YEAR -> Res.string.statistics_year
            StatisticsPeriod.ALL -> Res.string.statistics_all
        }

/** The label written out for screen readers. */
internal val StatisticsPeriod.description: StringResource
    get() =
        when (this) {
            StatisticsPeriod.LAST_30_DAYS -> Res.string.statistics_30_days_spoken
            StatisticsPeriod.LAST_90_DAYS -> Res.string.statistics_90_days_spoken
            StatisticsPeriod.LAST_YEAR -> Res.string.statistics_year_spoken
            StatisticsPeriod.ALL -> Res.string.statistics_all_spoken
        }

internal fun statisticsTitle(frequency: HabitFrequency): StringResource =
    when (frequency) {
        HabitFrequency.Daily -> Res.string.statistics_title_daily
        is HabitFrequency.Weekly -> Res.string.statistics_title_weekly
        HabitFrequency.None -> Res.string.statistics_title_no_goal
    }

internal fun formatPercent(statistics: HabitStatistics): UiText =
    statistics.percent?.let { uiText(Res.string.statistics_percent, it) } ?: uiText(Res.string.statistics_no_percent)

/** Such as "26 of 97 days". */
internal fun formatShare(
    statistics: HabitStatistics,
    frequency: HabitFrequency,
): UiText {
    val isWeekly = frequency is HabitFrequency.Weekly
    return if (statistics.counted == 0) {
        uiText(if (isWeekly) Res.string.statistics_no_weeks else Res.string.statistics_no_days)
    } else {
        val share = if (isWeekly) Res.plurals.statistics_weeks else Res.plurals.statistics_days
        uiTextFor(statistics.counted, share, statistics.met, statistics.counted)
    }
}

/** Labels with values that the share does not tell. */
internal fun statisticsTotals(
    habit: Habit,
    statistics: HabitStatistics,
): List<Pair<UiText, String>> =
    buildList {
        if (habit.frequency is HabitFrequency.Weekly) {
            add(uiText(Res.string.statistics_days_done) to statistics.daysDone.toString())
        }
        habit.unit?.let { unit -> add(uiText(Res.string.statistics_total, unit) to statistics.total.toString()) }
    }

internal fun chartTitle(
    frequency: HabitFrequency,
    barSize: StatisticsBarSize,
): UiText {
    val hasGoal = frequency != HabitFrequency.None
    return when (barSize) {
        StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> {
            uiTextFor(
                barSize.maxDays,
                if (hasGoal) {
                    Res.plurals.statistics_chart_done_per_days
                } else {
                    Res.plurals.statistics_chart_active_per_days
                },
            )
        }

        StatisticsBarSize.MONTH -> {
            uiText(
                if (hasGoal) Res.string.statistics_chart_done_by_month else Res.string.statistics_chart_active_by_month,
            )
        }

        StatisticsBarSize.QUARTER -> {
            uiText(
                if (hasGoal) {
                    Res.string.statistics_chart_done_by_quarter
                } else {
                    Res.string.statistics_chart_active_by_quarter
                },
            )
        }

        StatisticsBarSize.YEAR -> {
            uiText(
                if (hasGoal) Res.string.statistics_chart_done_by_year else Res.string.statistics_chart_active_by_year,
            )
        }
    }
}

internal fun formatBarLabel(
    bar: StatisticsBar,
    size: StatisticsBarSize,
): UiText =
    when (size) {
        StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> {
            formatShortDate(bar.start)
        }

        StatisticsBarSize.MONTH -> {
            uiText(bar.start.month.shortLabel)
        }

        StatisticsBarSize.QUARTER -> {
            val year = (bar.start.year % 100).toString().padStart(2, '0')
            uiText(Res.string.date_quarter_short, bar.quarter, year)
        }

        StatisticsBarSize.YEAR -> {
            plainText(bar.start.year.toString())
        }
    }

/** What a screen reader says about a bar, such as "December 2026, 14 of 23 days". */
internal fun formatBarDescription(
    bar: StatisticsBar,
    size: StatisticsBarSize,
): UiText {
    val time =
        when (size) {
            StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> {
                uiText(
                    Res.string.date_range_spoken,
                    uiText(bar.start.month.label),
                    bar.start.day,
                    uiText(bar.end.month.label),
                    bar.end.day,
                )
            }

            StatisticsBarSize.MONTH -> {
                formatMonth(bar.start.yearMonth)
            }

            StatisticsBarSize.QUARTER -> {
                uiText(Res.string.date_quarter, bar.quarter, bar.start.year)
            }

            StatisticsBarSize.YEAR -> {
                plainText(bar.start.year.toString())
            }
        }
    return uiTextFor(bar.daysCounted, Res.plurals.statistics_bar, time, bar.daysDone, bar.daysCounted)
}

private val StatisticsBar.quarter: Int
    get() = (start.month.number - 1) / 3 + 1
