package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.StatisticsBar
import dev.fyro.dailycommit.domain.StatisticsBarSize
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.text.assertText
import dev.fyro.dailycommit.text.read
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitStatisticsFormattingTest {
    private val weekly = HabitFrequency.Weekly(3)

    @Test
    fun shareNamesWhatItCounts() {
        assertText("26 of 97 days", formatShare(statistics(met = 26, counted = 97), HabitFrequency.None))
        assertText("0 of 1 day", formatShare(statistics(met = 0, counted = 1), HabitFrequency.Daily))
        assertText("1 of 1 week", formatShare(statistics(met = 1, counted = 1), weekly))
        assertText("No weeks to count yet", formatShare(statistics(met = 0, counted = 0), weekly))
    }

    @Test
    fun percentIsADashBeforeAnythingCounts() {
        assertText("27%", formatPercent(statistics(met = 26, counted = 97)))
        assertText("—", formatPercent(statistics(met = 0, counted = 0)))
    }

    @Test
    fun totalsShowOnlyWhatTheShareDoesNotTell() {
        val statistics = statistics(met = 2, counted = 3)
        val water = Habit(name = "Water", type = HabitType.COUNT, unit = "glasses")

        assertEquals(emptyList(), readTotals(Habit(name = "Journal"), statistics))
        assertEquals(listOf("Total glasses" to "12.5"), readTotals(water, statistics))
        assertEquals(
            listOf("Days done" to "7", "Total glasses" to "12.5"),
            readTotals(water.copy(frequency = weekly), statistics),
        )
    }

    @Test
    fun barsAreNamedByTheirSize() {
        val days = StatisticsBar(LocalDate(2026, 11, 30), LocalDate(2026, 12, 4), daysDone = 3, daysCounted = 5)
        val year = StatisticsBar(LocalDate(2026, 10, 1), LocalDate(2026, 10, 1), daysDone = 0, daysCounted = 1)

        assertText("Nov 30", formatBarLabel(days, StatisticsBarSize.FIVE_DAYS))
        assertText(
            "November 30 to December 4, 3 of 5 days",
            formatBarDescription(days, StatisticsBarSize.FIVE_DAYS),
        )
        assertText("Oct", formatBarLabel(year, StatisticsBarSize.MONTH))
        assertText("October 2026, 0 of 1 day", formatBarDescription(year, StatisticsBarSize.MONTH))
        assertText("Q4 '26", formatBarLabel(year, StatisticsBarSize.QUARTER))
        assertText("Q4 2026, 0 of 1 day", formatBarDescription(year, StatisticsBarSize.QUARTER))
        assertText("2026", formatBarLabel(year, StatisticsBarSize.YEAR))
    }

    private fun readTotals(
        habit: Habit,
        statistics: HabitStatistics,
    ) = statisticsTotals(habit, statistics).map { (label, value) -> label.read() to value }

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
