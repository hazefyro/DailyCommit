package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TodayHabitItemStateTest {
    @Test
    fun weeklyMarkCountsCompletedDaysAndDisappearsBelowTheGoal() {
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))

        assertFalse(sundayItem(gym, 20..22).isWeekComplete)
        assertTrue(sundayItem(gym, 21..23).isWeekComplete)
        assertTrue(sundayItem(gym, 21..24).isWeekComplete)
        assertFalse(sundayItem(gym, 21..22).isWeekComplete)
    }

    @Test
    fun onlyAFullCalendarWeekMarksADailyHabit() {
        val read = Habit(name = "Read")
        val noGoal = read.copy(frequency = HabitFrequency.None)

        assertFalse(todayItem(read, 17..23).isWeekComplete)
        assertFalse(sundayItem(read, 21..26).isWeekComplete)
        assertTrue(sundayItem(read, 21..27).isWeekComplete)
        assertFalse(sundayItem(noGoal, 21..27).isWeekComplete)
    }

    private fun sundayItem(
        habit: Habit,
        days: IntRange,
    ) = buildTodayHabitItem(
        habit = habit,
        totals = days.associate { LocalDate(2026, 12, it) to Fixed.ONE },
        today = LocalDate(2026, 12, 27),
        timeZone = TimeZone.UTC,
    )

    @Test
    fun onlyCheckInsAndCountsAtTheirTargetShowTheActionAsDone() {
        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(2))
        val coffee = Habit(name = "Coffee", type = HabitType.COUNT, targetValue = Fixed.ZERO)
        val pages = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.ONE)
        val checkIn = Habit(name = "Meditate")

        assertEquals(
            listOf(false, true, true),
            listOf(1, 2, 3).map { todayItem(water, *IntArray(it) { 23 }).isActionDone },
        )
        assertFalse(todayItem(coffee, 23).isActionDone)
        assertFalse(todayItem(pages, 23).isActionDone)
        assertTrue(todayItem(checkIn, 23).isActionDone)
        assertEquals(
            listOf(true, false, true, false, false),
            listOf(
                todayItem(checkIn),
                todayItem(checkIn, 23),
                todayItem(water, 23),
                todayItem(water, 23, 23),
                todayItem(pages),
            ).map { it.quickActionSavesEntry },
        )
        // Tapping it again clears the check-in and must not open the day.
        assertFalse(todayItem(checkIn, 23).isCountGoalMet)
    }

    @Test
    fun everySeventhDayInARowIsAFullStreakWeek() {
        val read = Habit(name = "Read")
        val everyDay = read.copy(frequency = HabitFrequency.Weekly(7))

        assertTrue(todayItem(read, 17..23).isFullStreakWeek)
        assertTrue(todayItem(read, 10..23).isFullStreakWeek)
        assertFalse(todayItem(read, 16..23).isFullStreakWeek)
        // The streak still counts seven days, but today is not done
        assertFalse(todayItem(read, 16..22).isFullStreakWeek)
        assertFalse(todayItem(everyDay, 1..23).isFullStreakWeek)
    }
}
