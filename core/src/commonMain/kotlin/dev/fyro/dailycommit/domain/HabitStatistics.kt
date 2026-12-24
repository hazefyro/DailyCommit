package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

private const val MONTHS_IN_QUARTER = 3
private const val MONTHS_IN_YEAR = 12
private const val MAX_BARS = 12

/** How far back [HabitStatistics] reach. */
enum class StatisticsPeriod {
    LAST_30_DAYS,
    LAST_90_DAYS,

    /** The current month and the 11 before it. */
    LAST_YEAR,
    ALL,
}

/** @property maxDays the most days that one bar can have. */
enum class StatisticsBarSize(
    val maxDays: Int,
) {
    FIVE_DAYS(5),
    TEN_DAYS(10),
    MONTH(31),
    QUARTER(92),
    YEAR(366),
}

/** @property daysCounted days that could be done, which is 0 before the habit started. */
data class StatisticsBar(
    val start: LocalDate,
    val end: LocalDate,
    val daysDone: Int,
    val daysCounted: Int,
)

/**
 * How regular a habit was in a period that ends today.
 *
 * @property start first day of the period, which can be earlier than the habit.
 * @property trackedFrom first day of the period on which the habit already existed.
 * @property met days with the goal met, or weeks for a weekly habit.
 * @property counted days or weeks that [met] is a share of.
 * @property bars from the oldest to the current one, without gaps.
 */
data class HabitStatistics(
    val period: StatisticsPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val trackedFrom: LocalDate,
    val met: Int,
    val counted: Int,
    val daysDone: Int,
    val total: Fixed,
    val barSize: StatisticsBarSize,
    val bars: List<StatisticsBar>,
) {
    /** Rounded, but 0 and 100 only when they are exact. Null when nothing counts yet. */
    val percent: Int?
        get() =
            when {
                counted == 0 -> null
                met == 0 -> 0
                met == counted -> 100
                else -> ((met * 200L + counted) / (counted * 2L)).toInt().coerceIn(1, 99)
            }
}

/**
 * Today and the current week count only once the goal is met, because they can still be done.
 *
 * @param trackedSince days before it never count, see [firstTrackedDate].
 * @return null for a habit without any entry.
 */
fun Habit.statistics(
    totals: DailyTotals,
    period: StatisticsPeriod,
    trackedSince: LocalDate,
    today: LocalDate,
): HabitStatistics? {
    if (totals.values.none { it > Fixed.ZERO }) return null

    val start = minOf(period.startOn(today) ?: trackedSince, today)
    val trackedFrom = trackedSince.coerceIn(start, today)
    val completed = completedDates(totals).filterTo(mutableSetOf()) { it in trackedFrom..today }
    val barSize = period.barSize(start, today)
    val bars = barStarts(start, today, barSize).toBars(completed, trackedFrom, today)
    val (met, counted) =
        when (val frequency = frequency) {
            is HabitFrequency.Weekly -> countWeeks(completed, frequency.times, start, trackedSince, today)
            HabitFrequency.Daily, HabitFrequency.None -> completed.size to bars.sumOf { it.daysCounted }
        }

    return HabitStatistics(
        period = period,
        start = start,
        end = today,
        trackedFrom = trackedFrom,
        met = met,
        counted = counted,
        daysDone = completed.size,
        total = totals.filterKeys { it in trackedFrom..today }.values.cappedSum(),
        barSize = barSize,
        bars = bars,
    )
}

private fun StatisticsPeriod.startOn(today: LocalDate): LocalDate? =
    when (this) {
        StatisticsPeriod.LAST_30_DAYS -> today.minus(29, DateTimeUnit.DAY)
        StatisticsPeriod.LAST_90_DAYS -> today.minus(89, DateTimeUnit.DAY)
        StatisticsPeriod.LAST_YEAR -> LocalDate(today.year, today.month, 1).minus(11, DateTimeUnit.MONTH)
        StatisticsPeriod.ALL -> null
    }

private fun StatisticsPeriod.barSize(
    start: LocalDate,
    today: LocalDate,
): StatisticsBarSize =
    when (this) {
        StatisticsPeriod.LAST_30_DAYS -> {
            StatisticsBarSize.FIVE_DAYS
        }

        StatisticsPeriod.LAST_90_DAYS -> {
            StatisticsBarSize.TEN_DAYS
        }

        StatisticsPeriod.LAST_YEAR -> {
            StatisticsBarSize.MONTH
        }

        // The smallest bars that fit next to each other.
        StatisticsPeriod.ALL -> {
            listOf(StatisticsBarSize.MONTH, StatisticsBarSize.QUARTER)
                .firstOrNull { barStarts(start, today, it).size <= MAX_BARS }
                ?: StatisticsBarSize.YEAR
        }
    }

/** The first bar starts on [start], and the next ones on whole months, quarters or years. */
private fun barStarts(
    start: LocalDate,
    today: LocalDate,
    size: StatisticsBarSize,
): List<LocalDate> {
    val firstOfMonth = LocalDate(start.year, start.month, 1)
    val monthInQuarter = (start.month.number - 1) % MONTHS_IN_QUARTER
    val (aligned, step) =
        when (size) {
            StatisticsBarSize.FIVE_DAYS, StatisticsBarSize.TEN_DAYS -> {
                start to DateTimeUnit.DayBased(size.maxDays)
            }

            StatisticsBarSize.MONTH -> {
                firstOfMonth to DateTimeUnit.MONTH
            }

            StatisticsBarSize.QUARTER -> {
                firstOfMonth.minus(monthInQuarter, DateTimeUnit.MONTH) to DateTimeUnit.MonthBased(MONTHS_IN_QUARTER)
            }

            StatisticsBarSize.YEAR -> {
                LocalDate(start.year, 1, 1) to DateTimeUnit.MonthBased(MONTHS_IN_YEAR)
            }
        }
    return generateSequence(aligned) { it.plus(1, step) }
        .takeWhile { it <= today }
        .map { maxOf(it, start) }
        .toList()
}

private fun List<LocalDate>.toBars(
    completed: Set<LocalDate>,
    trackedFrom: LocalDate,
    today: LocalDate,
): List<StatisticsBar> =
    mapIndexed { index, start ->
        val end = getOrNull(index + 1)?.minus(1, DateTimeUnit.DAY) ?: today
        val days = (maxOf(start, trackedFrom).daysUntil(end) + 1).coerceAtLeast(0)
        val isTodayOpen = end == today && today !in completed
        StatisticsBar(
            start = start,
            end = end,
            daysDone = completed.count { it in start..end },
            daysCounted = if (isTodayOpen) days - 1 else days,
        )
    }

/**
 * Leaves out a week that the start of the period cuts off. A week in which the habit started counts only when
 * its goal is met, because there was less time for it.
 */
private fun countWeeks(
    completed: Set<LocalDate>,
    goal: Int,
    start: LocalDate,
    trackedSince: LocalDate,
    today: LocalDate,
): Pair<Int, Int> {
    val daysDone = completed.groupingBy { it.startOfWeek() }.eachCount()
    val weeks =
        generateSequence(maxOf(start, minOf(trackedSince, today)).startOfWeek()) { it.plus(1, DateTimeUnit.WEEK) }
            .takeWhile { it <= today }
            .filter { it >= start || trackedSince >= start }
            .toList()
    val met = weeks.count { (daysDone[it] ?: 0) >= goal }
    val missed = weeks.count { (daysDone[it] ?: 0) < goal && it >= trackedSince && it < today.startOfWeek() }
    return met to met + missed
}

/** Stops at the largest amount instead of failing, unlike the total of a day, which the user can correct. */
private fun Collection<Fixed>.cappedSum(): Fixed =
    fold(Fixed.ZERO) { sum, value -> if (value.raw > Long.MAX_VALUE - sum.raw) Fixed(Long.MAX_VALUE) else sum + value }
