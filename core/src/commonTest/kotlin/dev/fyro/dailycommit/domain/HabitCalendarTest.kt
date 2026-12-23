package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class HabitCalendarTest {
    @Test
    fun monthOverviewClassifiesCompletePartialMissedTodayAndFutureDays() {
        val water =
            Habit(
                name = "Drink Water",
                type = HabitType.COUNT,
                targetValue = Fixed.of(8),
                unit = "glasses",
                icon = HabitIcon.DROPLET,
                color = HabitColor.BLUE,
            )
        val today = LocalDate(2026, Month.DECEMBER, 20)
        val completions =
            listOf(
                HabitCompletion(habitId = water.id, value = Fixed.of(3), date = LocalDate(2026, Month.DECEMBER, 1)),
                HabitCompletion(habitId = water.id, value = Fixed.of(8), date = LocalDate(2026, Month.DECEMBER, 2)),
                HabitCompletion(habitId = water.id, value = Fixed.of(5), date = today),
            )

        val days = water.monthOverview(2026, Month.DECEMBER, completions, today)

        assertEquals(31, days.size)

        val dec1 = days[0]
        assertEquals(DayStatus.PARTIAL, dec1.status)
        assertEquals(Fixed.of(3), dec1.total)
        assertEquals(3.0 / 8.0, dec1.progress)
        assertFalse(dec1.isToday)

        val dec2 = days[1]
        assertEquals(DayStatus.COMPLETE, dec2.status)
        assertEquals(Fixed.of(8), dec2.total)
        assertEquals(1.0, dec2.progress)

        val dec7 = days[6]
        assertEquals(DayStatus.MISSED, dec7.status)
        assertEquals(Fixed.ZERO, dec7.total)
        assertEquals(0.0, dec7.progress)

        val dec20 = days[19]
        assertEquals(DayStatus.PARTIAL, dec20.status)
        assertEquals(Fixed.of(5), dec20.total)
        assertEquals(5.0 / 8.0, dec20.progress)
        assertTrue(dec20.isToday)

        val dec21 = days[20]
        assertEquals(DayStatus.FUTURE, dec21.status)
        assertFalse(dec21.isToday)
    }

    @Test
    fun monthOverviewHandlesLeapAndNonLeapFebruary() {
        val habit = Habit(name = "Daily Commit")
        val today = LocalDate(2028, Month.FEBRUARY, 15)

        val leapFeb = habit.monthOverview(2028, Month.FEBRUARY, emptyList(), today)
        val regularFeb = habit.monthOverview(2026, Month.FEBRUARY, emptyList(), today)

        assertEquals(29, leapFeb.size)
        assertEquals(28, regularFeb.size)
    }

    @Test
    fun smallestPositiveTargetDistinguishesAbsentAndCompletedDays() {
        val microHabit =
            Habit(
                name = "Micro target",
                type = HabitType.MEASURABLE,
                targetValue = Fixed(1L),
                color = HabitColor.EMERALD,
            )
        val today = LocalDate(2026, Month.DECEMBER, 20)

        val absentState = microHabit.dayState(date = today, completions = emptyList(), today = today)
        assertEquals(DayStatus.MISSED, absentState.status)
        assertEquals(Fixed.ZERO, absentState.total)
        assertEquals(0.0, absentState.progress)
        assertTrue(absentState.isToday)

        val completedState =
            microHabit.dayState(
                date = today,
                completions = listOf(HabitCompletion(habitId = microHabit.id, value = Fixed(1L), date = today)),
                today = today,
            )
        assertEquals(DayStatus.COMPLETE, completedState.status)
        assertEquals(Fixed(1L), completedState.total)
        assertEquals(1.0, completedState.progress)
        assertTrue(completedState.isToday)
    }

    @Test
    fun firstTrackedDateIsTheEarlierOfCreationAndFirstEntry() {
        val habit = Habit(name = "Read", createdAt = Instant.parse("2026-12-10T23:30:00Z"))

        fun entryOn(day: Int) = HabitCompletion(habitId = habit.id, date = LocalDate(2026, Month.DECEMBER, day))

        assertEquals(LocalDate(2026, 12, 10), habit.firstTrackedDate(emptyList(), TimeZone.UTC))
        assertEquals(LocalDate(2026, 12, 11), habit.firstTrackedDate(emptyList(), UtcOffset(hours = 1).asTimeZone()))
        assertEquals(LocalDate(2026, 12, 10), habit.firstTrackedDate(listOf(entryOn(12)), TimeZone.UTC))
        assertEquals(LocalDate(2026, 12, 3), habit.firstTrackedDate(listOf(entryOn(12), entryOn(3)), TimeZone.UTC))
    }
}
