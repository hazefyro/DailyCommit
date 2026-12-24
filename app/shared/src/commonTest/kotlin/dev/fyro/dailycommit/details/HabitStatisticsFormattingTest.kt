package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsBar
import dev.fyro.dailycommit.domain.StatisticsBarSize
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitStatisticsFormattingTest {
    private val weekly = HabitFrequency.Weekly(3)

    @Test
    fun shareNamesWhatItCounts() {
        assertEquals("26 of 97 days", formatShare(statistics(met = 26, counted = 97), HabitFrequency.None))
        assertEquals("0 of 1 day", formatShare(statistics(met = 0, counted = 1), HabitFrequency.Daily))
        assertEquals("1 of 1 week", formatShare(statistics(met = 1, counted = 1), weekly))
        assertEquals("No weeks to count yet", formatShare(statistics(met = 0, counted = 0), weekly))
    }

    @Test
    fun percentIsADashBeforeAnythingCounts() {
        assertEquals("27%", formatPercent(statistics(met = 26, counted = 97)))
        assertEquals("—", formatPercent(statistics(met = 0, counted = 0)))
    }

    @Test
    fun totalsShowOnlyWhatTheShareDoesNotTell() {
        val statistics = statistics(met = 2, counted = 3)
        val water = Habit(name = "Water", type = HabitType.COUNT, unit = "glasses")

        assertEquals(emptyList(), statisticsTotals(Habit(name = "Journal"), statistics))
        assertEquals(listOf("Total glasses" to "12.5"), statisticsTotals(water, statistics))
        assertEquals(
            listOf("Days done" to "7", "Total glasses" to "12.5"),
            statisticsTotals(water.copy(frequency = weekly), statistics),
        )
    }

    @Test
    fun barsAreNamedByTheirSize() {
        val days = StatisticsBar(LocalDate(2026, 11, 30), LocalDate(2026, 12, 4), daysDone = 3, daysCounted = 5)
        val year = StatisticsBar(LocalDate(2026, 10, 1), LocalDate(2026, 10, 1), daysDone = 0, daysCounted = 1)

        assertEquals("Nov 30", formatBarLabel(days, StatisticsBarSize.FIVE_DAYS))
        assertEquals(
            "November 30 to December 4, 3 of 5 days",
            formatBarDescription(days, StatisticsBarSize.FIVE_DAYS),
        )
        assertEquals("Oct", formatBarLabel(year, StatisticsBarSize.MONTH))
        assertEquals("October 2026, 0 of 1 day", formatBarDescription(year, StatisticsBarSize.MONTH))
        assertEquals("Q4 '26", formatBarLabel(year, StatisticsBarSize.QUARTER))
        assertEquals("Q4 2026, 0 of 1 day", formatBarDescription(year, StatisticsBarSize.QUARTER))
        assertEquals("2026", formatBarLabel(year, StatisticsBarSize.YEAR))
    }

    private fun statistics(
        met: Int,
        counted: Int,
    ) = HabitStatistics(
        period = StatisticsPeriod.ALL,
        start = LocalDate(2026, 12, 1),
        end = LocalDate(2026, 12, 24),
        trackedFrom = LocalDate(2026, 12, 1),
        met = met,
        counted = counted,
        daysDone = 7,
        total = Fixed.of(12.5),
        barSize = StatisticsBarSize.MONTH,
        bars = emptyList(),
    )
}
