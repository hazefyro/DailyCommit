package dev.fyro.dailycommit.reminders

import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.text.assertText
import dev.fyro.dailycommit.text.read
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderTextTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 23)
    private val book =
        Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(100), unit = "pages")

    private fun text(
        habit: Habit,
        vararg entries: Pair<Int, Int>,
    ): String {
        val completions =
            entries.map { [day, value] ->
                HabitCompletion(habitId = habit.id, value = Fixed.of(value.toLong()), date = LocalDate(2026, 12, day))
            }
        return formatReminderText(habit, habit.dailyTotals(completions), today).read()
    }

    @Test
    fun showsTheAmountOfToday() {
        assertEquals("40 / 100 pages today", text(book, 22 to 100, 23 to 30, 23 to 10))
        assertEquals("0 / 100 pages today", text(book))
        assertEquals("0 / 100 today", text(book.copy(unit = null, frequency = HabitFrequency.None)))
    }

    @Test
    fun showsThatAHabitWithoutAnAmountIsNotDone() {
        assertEquals("Not done yet today", text(Habit(name = "Meditate"), 22 to 1))
        assertEquals("Not done yet today", text(book.copy(targetValue = Fixed.ZERO)))
    }

    @Test
    fun showsTheDaysOfTheWeekForAWeeklyGoal() {
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))

        assertEquals("1 / 3 this week", text(gym, 20 to 1, 21 to 1))
        assertEquals("1 / 3 this week", text(book.copy(frequency = HabitFrequency.Weekly(3)), 22 to 100, 23 to 40))
    }

    @Test
    fun formatsTheTimeLikeTheDevice() {
        assertText("08:05", formatReminderTime(LocalTime(8, 5), is24Hour = true))
        assertText("00:00", formatReminderTime(LocalTime(0, 0), is24Hour = true))

        assertText("12:00 AM", formatReminderTime(LocalTime(0, 0), is24Hour = false))
        assertText("8:05 AM", formatReminderTime(LocalTime(8, 5), is24Hour = false))
        assertText("12:30 PM", formatReminderTime(LocalTime(12, 30), is24Hour = false))
        assertText("8:00 PM", formatReminderTime(LocalTime(20, 0), is24Hour = false))
    }
}
