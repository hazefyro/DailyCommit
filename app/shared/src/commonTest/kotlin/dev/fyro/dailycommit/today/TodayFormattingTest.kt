package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.components.habitCardStats
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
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
        val item = item(Habit(name = "Read"), 21, 22, 23)

        assertEquals(listOf("3d streak", "3d best"), item.cardTexts())
        assertEquals(listOf("3 day streak", "Best streak: 3 days"), habitCardStats(item).map { it.description })
        assertEquals("3 day streak", formatHabitSubtitle(item))
        assertEquals(emptyList(), habitPeriodStats(item))
        assertEquals("Not done yet", formatHabitSubtitle(item(Habit(name = "Read"))))
    }

    @Test
    fun weeklyHabitShowsStreakInWeeksAndThisWeek() {
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
        val item = item(gym, 14, 16, 19, 22)

        assertEquals(listOf("1w streak", "1 / 3 this week", "1w best"), item.cardTexts())
        assertNull(formatHabitSubtitle(item))
        assertEquals(listOf("1 week streak", "1 / 3 this week"), habitPeriodStats(item).map { it.description })
        assertEquals(listOf("0 / 3 this week"), habitPeriodStats(item(gym)).map { it.description })
    }

    @Test
    fun habitWithoutGoalShowsTimesThisMonth() {
        val swim = Habit(name = "Swim", frequency = HabitFrequency.None)

        assertEquals(listOf("4 times this month"), item(swim, 1, 5, 9, 23).cardTexts())
        assertEquals(listOf("1 time this month"), item(swim, 9).cardTexts())
        assertNull(formatHabitSubtitle(item(swim, 9)))
    }

    @Test
    fun onlyCheckInsAndCountsAtTheirTargetShowTheActionAsDone() {
        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(2))
        val coffee = Habit(name = "Coffee", type = HabitType.COUNT, targetValue = Fixed.ZERO)
        val pages = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.ONE)
        val checkIn = Habit(name = "Meditate")

        assertEquals(listOf(false, true, true), listOf(1, 2, 3).map { item(water, *IntArray(it) { 23 }).isActionDone })
        assertFalse(item(coffee, 23).isActionDone)
        assertFalse(item(pages, 23).isActionDone)
        assertTrue(item(checkIn, 23).isActionDone)
        assertEquals(
            listOf(true, false, true, false, false),
            listOf(item(checkIn), item(checkIn, 23), item(water, 23), item(water, 23, 23), item(pages))
                .map { it.quickActionSavesEntry },
        )
        // Tapping it again clears the check-in and must not open the day.
        assertFalse(item(checkIn, 23).isCountGoalMet)
    }

    @Test
    fun everySeventhDayInARowIsAFullStreakWeek() {
        val read = Habit(name = "Read")
        val everyDay = read.copy(frequency = HabitFrequency.Weekly(7))

        assertTrue(item(read, 17..23).isFullStreakWeek)
        assertTrue(item(read, 10..23).isFullStreakWeek)
        assertFalse(item(read, 16..23).isFullStreakWeek)
        // The streak still counts seven days, but today is not done
        assertFalse(item(read, 16..22).isFullStreakWeek)
        assertFalse(item(everyDay, 1..23).isFullStreakWeek)
    }

    @Test
    fun amountKeepsItsUnit() {
        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")

        assertEquals("5 / 8 glasses", formatTodayAmount(water, Fixed.of(5)))
        assertEquals("5 glasses today", formatTodayAmount(water.copy(targetValue = Fixed.ZERO), Fixed.of(5)))
        assertNull(formatTodayAmount(Habit(name = "Read"), Fixed.ONE))
    }

    @Test
    fun dayOfAnotherYearShowsTheYear() {
        assertEquals("Sunday, December 20", formatTodayDate(LocalDate(2026, 12, 20), today))
        assertEquals("Saturday, December 20, 2025", formatTodayDate(LocalDate(2025, 12, 20), today))
    }

    private fun TodayHabitItem.cardTexts() = habitCardStats(this).map { "${it.value} ${it.label}" }

    private fun item(
        habit: Habit,
        vararg days: Int,
    ): TodayHabitItem = item(habit, days.asIterable())

    private fun item(
        habit: Habit,
        days: Iterable<Int>,
    ): TodayHabitItem =
        buildTodayHabitItem(
            habit = habit,
            totals =
                habit.dailyTotals(
                    days.map { HabitCompletion(habitId = habit.id, date = LocalDate(2026, 12, it), value = Fixed.ONE) },
                ),
            today = today,
            timeZone = TimeZone.UTC,
        )
}
