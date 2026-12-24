package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsBar
import dev.fyro.dailycommit.domain.StatisticsBarSize
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.today.fullMonthLabel
import dev.fyro.dailycommit.today.shortMonthLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth

internal val StatisticsPeriod.label: String
    get() =
        when (this) {
            StatisticsPeriod.LAST_30_DAYS -> "30D"
            StatisticsPeriod.LAST_90_DAYS -> "90D"
            StatisticsPeriod.LAST_YEAR -> "1Y"
            StatisticsPeriod.ALL -> "All"
        }

/** The label written out for screen readers. */
internal val StatisticsPeriod.description: String
    get() =
        when (this) {
            StatisticsPeriod.LAST_30_DAYS -> "Last 30 days"
            StatisticsPeriod.LAST_90_DAYS -> "Last 90 days"
            StatisticsPeriod.LAST_YEAR -> "Last 12 months"
            StatisticsPeriod.ALL -> "Whole history"
        }

internal fun statisticsTitle(frequency: HabitFrequency): String =
    when (frequency) {
        HabitFrequency.Daily -> "Daily consistency"
        is HabitFrequency.Weekly -> "Weekly consistency"
        HabitFrequency.None -> "Activity rate"
    }

internal fun formatPercent(statistics: HabitStatistics): String = statistics.percent?.let { "$it%" } ?: "—"

/** Such as "26 of 97 days". */
internal fun formatShare(
    statistics: HabitStatistics,
    frequency: HabitFrequency,
): String {
    val unit = if (frequency is HabitFrequency.Weekly) "week" else "day"
    return when (statistics.counted) {
        0 -> "No ${unit}s to count yet"
        1 -> "${statistics.met} of 1 $unit"
        else -> "${statistics.met} of ${statistics.counted} ${unit}s"
    }
}

/** Labels with values that the share does not tell. */
internal fun statisticsTotals(
    habit: Habit,
    statistics: HabitStatistics,
): List<Pair<String, String>> =
    buildList {
        if (habit.frequency is HabitFrequency.Weekly) add("Days done" to statistics.daysDone.toString())
        habit.unit?.let { unit -> add("Total $unit" to statistics.total.toString()) }
    }

internal fun chartTitle(
    frequency: HabitFrequency,
    barSize: StatisticsBarSize,
): String {
    val days = if (frequency == HabitFrequency.None) "Active days" else "Days done"
    return when (barSize) {
        StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> "$days per ${barSize.maxDays} days"
        StatisticsBarSize.MONTH -> "$days by month"
        StatisticsBarSize.QUARTER -> "$days by quarter"
        StatisticsBarSize.YEAR -> "$days by year"
    }
}

/** Such as "Dec 24, 2026". */
internal fun formatShortDate(date: LocalDate): String = "${formatMonthDay(date)}, ${date.year}"

private fun formatMonthDay(date: LocalDate): String = "${shortMonthLabel(date.month)} ${date.day}"

internal fun formatBarLabel(
    bar: StatisticsBar,
    size: StatisticsBarSize,
): String =
    when (size) {
        StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> formatMonthDay(bar.start)
        StatisticsBarSize.MONTH -> shortMonthLabel(bar.start.month)
        StatisticsBarSize.QUARTER -> "${quarterOf(bar)} '${(bar.start.year % 100).toString().padStart(2, '0')}"
        StatisticsBarSize.YEAR -> bar.start.year.toString()
    }

/** What a screen reader says about a bar, such as "December 2026, 14 of 23 days". */
internal fun formatBarDescription(
    bar: StatisticsBar,
    size: StatisticsBarSize,
): String {
    val time =
        when (size) {
            StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> {
                "${fullMonthLabel(bar.start.month)} ${bar.start.day} to ${fullMonthLabel(bar.end.month)} ${bar.end.day}"
            }

            StatisticsBarSize.MONTH -> {
                formatMonth(bar.start.yearMonth)
            }

            StatisticsBarSize.QUARTER -> {
                "${quarterOf(bar)} ${bar.start.year}"
            }

            StatisticsBarSize.YEAR -> {
                bar.start.year.toString()
            }
        }
    return "$time, ${bar.daysDone} of ${bar.daysCounted} ${if (bar.daysCounted == 1) "day" else "days"}"
}

private fun quarterOf(bar: StatisticsBar): String = "Q${(bar.start.month.number - 1) / 3 + 1}"
