package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.components.habitCardStats
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.text.assertText
import dev.fyro.dailycommit.text.formatFullDate
import dev.fyro.dailycommit.text.read
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TodayFormattingTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun dailyHabitShowsStreakInDays() {
        val item = todayItem(Habit(name = "Read"), 21, 22, 23)

        assertEquals(listOf("3d streak", "3d best"), item.cardTexts())
        assertEquals(listOf("3 day streak", "Best streak: 3 days"), habitCardStats(item).map { it.description.read() })
        assertText("3 day streak", formatHabitSubtitle(item))
        assertEquals(emptyList(), habitPeriodStats(item))
        assertText("Not done yet", formatHabitSubtitle(todayItem(Habit(name = "Read"))))
    }

    @Test
    fun weeklyHabitShowsStreakInWeeksAndThisWeek() {
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
        val item = todayItem(gym, 14, 16, 19, 22)

        assertEquals(listOf("1w streak", "1 / 3 this week", "1w best"), item.cardTexts())
        assertNull(formatHabitSubtitle(item))
        assertEquals(listOf("1 week streak", "1 / 3 this week"), habitPeriodStats(item).map { it.description.read() })
        assertEquals(listOf("0 / 3 this week"), habitPeriodStats(todayItem(gym)).map { it.description.read() })
    }

    @Test
    fun habitWithoutGoalShowsTimesThisMonth() {
        val swim = Habit(name = "Swim", frequency = HabitFrequency.None)

        assertEquals(listOf("4 times this month"), todayItem(swim, 1, 5, 9, 23).cardTexts())
        assertEquals(listOf("1 time this month"), todayItem(swim, 9).cardTexts())
        assertNull(formatHabitSubtitle(todayItem(swim, 9)))
    }

    @Test
    fun amountKeepsItsUnit() {
        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")

        assertText("5 / 8 glasses", formatTodayAmount(water, Fixed.of(5)))
        assertText("5 glasses today", formatTodayAmount(water.copy(targetValue = Fixed.ZERO), Fixed.of(5)))
        assertNull(formatTodayAmount(Habit(name = "Read"), Fixed.ONE))
    }

    @Test
    fun dayOfAnotherYearShowsTheYear() {
        assertText("Sunday, December 20", formatFullDate(LocalDate(2026, 12, 20), today))
        assertText("Saturday, December 20, 2025", formatFullDate(LocalDate(2025, 12, 20), today))
    }

    @Test
    fun shortLabelsFitTheirButtons() {
        assertText("12d", formatStreakLength(12, StreakUnit.DAYS))
        assertText("3w", formatStreakLength(3, StreakUnit.WEEKS))

        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        assertNull(formatQuickActionLabel(water, isDone = false, wide = false))
        assertText("1 glasses", formatQuickActionLabel(water, isDone = false, wide = true))
        assertNull(formatQuickActionLabel(water, isDone = true, wide = true))

        val read = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(100), unit = "pages")
        assertText("Log", formatQuickActionLabel(read, isDone = false, wide = false))
        assertText("Log pages", formatQuickActionLabel(read, isDone = false, wide = true))
    }

    private fun TodayHabitItem.cardTexts() = habitCardStats(this).map { "${it.value.read()} ${it.label.read()}" }
}
