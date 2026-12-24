package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HabitStatisticsTest {
    private val read =
        Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(10), unit = "pages")
    private val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(2))
    private val journal = Habit(name = "Journal", frequency = HabitFrequency.None)

    // Thursday, week of December 21 to 27
    private val today = LocalDate(2026, 12, 24)

    @Test
    fun aHabitWithoutEntriesHasNoStatistics() {
        assertNull(read.statistics(emptyMap(), StatisticsPeriod.ALL, today, today))
        assertNull(read.statistics(mapOf(today to Fixed.ZERO), StatisticsPeriod.ALL, today, today))
    }

    @Test
    fun aDailyHabitCountsDaysWithTheGoalMet() {
        val totals =
            mapOf(
                LocalDate(2026, 12, 20) to Fixed.of(10),
                LocalDate(2026, 12, 21) to Fixed.of(4),
                LocalDate(2026, 12, 23) to Fixed.of(15),
            )

        val statistics = read.statisticsOf(totals, trackedSince = LocalDate(2026, 12, 20))

        assertEquals(2 to 4, statistics.met to statistics.counted)
        assertEquals(50, statistics.percent)
        assertEquals(Fixed.of(29), statistics.total)
        assertEquals(LocalDate(2026, 12, 20), statistics.trackedFrom)
    }

    @Test
    fun todayCountsOnlyOnceItIsDone() {
        val yesterday = LocalDate(2026, 12, 23)
        val open = mapOf(yesterday to Fixed.of(10), today to Fixed.of(9))

        val before = read.statisticsOf(open, trackedSince = yesterday)
        val after = read.statisticsOf(open + (today to Fixed.of(10)), trackedSince = yesterday)

        assertEquals(1 to 1, before.met to before.counted)
        assertEquals(2 to 2, after.met to after.counted)
        assertEquals(1, before.bars.last().daysCounted)
        assertEquals(2, after.bars.last().daysCounted)
    }

    @Test
    fun aHabitStartedTodayHasNoShareUntilItIsDone() {
        for (period in StatisticsPeriod.entries) {
            val open = read.statisticsOf(mapOf(today to Fixed.ONE), today, period)
            assertEquals(0, open.counted)
            assertNull(open.percent)

            val done = read.statisticsOf(mapOf(today to Fixed.of(10)), today, period)
            assertEquals(100, done.percent)
            assertEquals(1, done.bars.sumOf { it.daysCounted })
        }
    }

    @Test
    fun aHabitWithoutGoalCountsActiveDaysSinceItStarted() {
        val totals = doneOn("2026-12-15", "2026-12-20", "2026-12-24")

        val statistics = journal.statisticsOf(totals, trackedSince = LocalDate(2026, 12, 15))

        assertEquals(3 to 10, statistics.met to statistics.counted)
        assertEquals(30, statistics.percent)
    }

    @Test
    fun aWeeklyHabitCountsWholeWeeks() {
        // Met, missed with one day, met, and the current week is still open.
        val totals =
            doneOn("2026-11-30", "2026-12-06", "2026-12-09", "2026-12-14", "2026-12-15", "2026-12-16", "2026-12-21")

        val statistics = gym.statisticsOf(totals, trackedSince = LocalDate(2026, 11, 30))

        assertEquals(2 to 3, statistics.met to statistics.counted)
        assertEquals(67, statistics.percent)
        assertEquals(7, statistics.daysDone)
    }

    @Test
    fun theCurrentWeekCountsOnceItsGoalIsMet() {
        val totals = doneOn("2026-12-14", "2026-12-21", "2026-12-24")

        val statistics = gym.statisticsOf(totals, trackedSince = LocalDate(2026, 12, 14))

        assertEquals(1 to 2, statistics.met to statistics.counted)
    }

    @Test
    fun theWeekInWhichAHabitStartedCountsOnlyWhenItsGoalIsMet() {
        val friday = LocalDate(2026, 12, 11)
        val nextWeek = arrayOf("2026-12-14", "2026-12-15")

        val missed = gym.statisticsOf(doneOn("2026-12-11", *nextWeek), trackedSince = friday)
        val met = gym.statisticsOf(doneOn("2026-12-11", "2026-12-12", *nextWeek), trackedSince = friday)

        assertEquals(1 to 1, missed.met to missed.counted)
        assertEquals(2 to 2, met.met to met.counted)
    }

    @Test
    fun aWeekCutOffByTheStartOfThePeriodDoesNotCount() {
        // The last 30 days start on Wednesday, November 25.
        val totals = doneOn("2026-11-25", "2026-11-26", "2026-12-01", "2026-12-02")

        val statistics =
            gym.statisticsOf(totals, trackedSince = LocalDate(2026, 1, 1), StatisticsPeriod.LAST_30_DAYS)

        assertEquals(1 to 3, statistics.met to statistics.counted)
        assertEquals(4, statistics.daysDone)
    }

    @Test
    fun aWeekWithTheStartOfBothThePeriodAndTheHabitCountsWhenItsGoalIsMet() {
        val totals = doneOn("2026-11-26", "2026-11-27")

        val statistics =
            gym.statisticsOf(totals, trackedSince = LocalDate(2026, 11, 26), StatisticsPeriod.LAST_30_DAYS)

        assertEquals(1 to 4, statistics.met to statistics.counted)
    }

    @Test
    fun entriesBeforeThePeriodDoNotCount() {
        val totals = dailyFrom(LocalDate(2026, 1, 1), days = 100, value = Fixed.of(10))

        val statistics = read.statisticsOf(totals, LocalDate(2026, 1, 1), StatisticsPeriod.LAST_30_DAYS)

        assertEquals(0 to 29, statistics.met to statistics.counted)
        assertEquals(0, statistics.percent)
        assertEquals(Fixed.ZERO, statistics.total)
    }

    @Test
    fun shortPeriodsHaveBarsOfEqualLength() {
        val totals = mapOf(today to Fixed.of(10))
        val since = LocalDate(2026, 1, 1)

        val month = read.statisticsOf(totals, since, StatisticsPeriod.LAST_30_DAYS)
        val quarter = read.statisticsOf(totals, since, StatisticsPeriod.LAST_90_DAYS)

        assertEquals(LocalDate(2026, 11, 25), month.start)
        assertEquals(List(6) { 5 }, month.bars.map { it.daysCounted })
        assertEquals(LocalDate(2026, 9, 26), quarter.start)
        assertEquals(List(9) { 10 }, quarter.bars.map { it.daysCounted })
        assertEquals(today, quarter.bars.last().end)
    }

    @Test
    fun aYearHasTheCurrentMonthAndTheElevenBeforeIt() {
        val march = LocalDate(2026, 3, 10)
        val since = LocalDate(2025, 6, 21)
        val totals = dailyFrom(LocalDate(2025, 12, 30), days = 4, value = Fixed.of(10))

        val statistics = assertNotNull(read.statistics(totals, StatisticsPeriod.LAST_YEAR, since, march))

        assertEquals(LocalDate(2025, 4, 1), statistics.start)
        assertEquals(since, statistics.trackedFrom)
        assertEquals(12, statistics.bars.size)
        assertEquals(listOf(0, 0, 10, 31), statistics.bars.take(4).map { it.daysCounted })
        assertEquals(listOf(2, 2, 0, 0), statistics.bars.takeLast(4).map { it.daysDone })
        assertEquals(LocalDate(2025, 12, 1), statistics.bars[8].start)
        assertEquals(LocalDate(2025, 12, 31), statistics.bars[8].end)
    }

    @Test
    fun theWholeHistoryGetsLargerBarsAsItGrows() {
        val totals = mapOf(today to Fixed.of(10))

        fun barsSince(date: LocalDate) =
            read.statisticsOf(totals, trackedSince = date).let { it.barSize to it.bars.size }

        assertEquals(StatisticsBarSize.MONTH to 12, barsSince(LocalDate(2026, 1, 31)))
        assertEquals(StatisticsBarSize.QUARTER to 5, barsSince(LocalDate(2025, 12, 31)))
        assertEquals(StatisticsBarSize.QUARTER to 12, barsSince(LocalDate(2024, 1, 1)))
        assertEquals(StatisticsBarSize.YEAR to 4, barsSince(LocalDate(2023, 12, 31)))
    }

    @Test
    fun barsOfTheWholeHistoryStartWithTheHabit() {
        val since = LocalDate(2025, 5, 20)
        val totals = dailyFrom(since, days = 60, value = Fixed.of(10))

        val bars = read.statisticsOf(totals, since).bars

        assertEquals(StatisticsBar(since, LocalDate(2025, 6, 30), daysDone = 42, daysCounted = 42), bars[0])
        assertEquals(StatisticsBar(LocalDate(2025, 7, 1), LocalDate(2025, 9, 30), 18, 92), bars[1])
    }

    @Test
    fun roundingNeverClaimsAPerfectOrEmptyPeriod() {
        val since = today.minus(300, DateTimeUnit.DAY)

        val almost = dailyFrom(since, days = 299, value = Fixed.of(10))
        val barely = dailyFrom(since, days = 1, value = Fixed.of(10))

        assertEquals(99, read.statisticsOf(almost, since).percent)
        assertEquals(1, read.statisticsOf(barely, since).percent)
    }

    @Test
    fun aHugeTotalStopsAtTheLimit() {
        val huge = Fixed(Long.MAX_VALUE - 1)
        val totals = dailyFrom(LocalDate(2026, 12, 20), days = 3, value = huge)

        assertEquals(Fixed(Long.MAX_VALUE), read.statisticsOf(totals, LocalDate(2026, 12, 20)).total)
    }

    @Test
    fun aHabitFromTheFutureStartsToday() {
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        val totals = doneOn("2026-12-25")

        for (habit in listOf(read, gym, journal)) {
            val statistics = habit.statisticsOf(totals, trackedSince = tomorrow)

            assertEquals(today, statistics.start)
            assertNull(statistics.percent)
        }
    }

    private fun Habit.statisticsOf(
        totals: DailyTotals,
        trackedSince: LocalDate,
        period: StatisticsPeriod = StatisticsPeriod.ALL,
    ) = assertNotNull(statistics(totals, period, trackedSince, today))

    private fun doneOn(vararg dates: String): DailyTotals = dates.associate { LocalDate.parse(it) to Fixed.ONE }

    private fun dailyFrom(
        start: LocalDate,
        days: Int,
        value: Fixed,
    ): DailyTotals = List(days) { start.plus(it, DateTimeUnit.DAY) to value }.toMap()
}
