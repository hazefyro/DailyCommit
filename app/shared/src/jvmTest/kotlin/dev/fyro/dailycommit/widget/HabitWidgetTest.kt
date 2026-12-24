package dev.fyro.dailycommit.widget

import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class HabitWidgetTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 23)
    private val water =
        Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")

    private fun load(
        habit: Habit,
        vararg entries: Pair<Int, Long>,
    ): HabitWidget {
        val completions =
            entries.map { [day, value] ->
                HabitCompletion(habitId = habit.id, value = Fixed.of(value), date = LocalDate(2026, 12, day))
            }
        return runBlocking { loadHabitWidget(habit, habit.dailyTotals(completions), today, TimeZone.UTC) }
    }

    private fun loadActive(
        habit: Habit,
        vararg entries: Pair<Int, Long>,
    ): ActiveHabitWidget = assertIs<ActiveHabitWidget>(load(habit, *entries))

    private fun assertProgress(
        expected: String,
        expectedShort: String?,
        widget: ActiveHabitWidget,
    ) {
        assertEquals(expected, widget.progress)
        assertEquals(expectedShort, widget.shortProgress)
    }

    @Test
    fun showsTheProgressThatFitsTheGoal() {
        val read = Habit(name = "Read")
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
        val walk = Habit(name = "Walk", frequency = HabitFrequency.None)

        assertProgress("2 day streak", "2d", loadActive(read, 21 to 1, 22 to 1))
        assertProgress("Not done yet", null, loadActive(read))
        assertProgress("3 / 8 glasses", "3 / 8", loadActive(water, 23 to 3))
        assertProgress("1 / 3 this week", "1 / 3", loadActive(gym, 20 to 1, 22 to 1))
        assertProgress("2 times this month", "2 times", loadActive(walk, 3 to 1, 22 to 1))
        assertProgress(
            "4 km today",
            "4",
            loadActive(
                Habit(name = "Run", type = HabitType.MEASURABLE, targetValue = Fixed.ZERO, unit = "km"),
                23 to 4,
            ),
        )
    }

    @Test
    fun buttonDoesTheSameAsOnToday() {
        val read = Habit(name = "Read")
        val run = Habit(name = "Run", type = HabitType.MEASURABLE, targetValue = Fixed.of(5), unit = "km")

        fun ActiveHabitWidget.button() = Triple(action, actionLabel, actionDescription)

        assertEquals(Triple(HabitWidgetAction.SAVE_ENTRY, "Commit", "Commit"), loadActive(read).button())
        assertEquals(Triple(HabitWidgetAction.SAVE_ENTRY, "Done", "Done"), loadActive(read, 23 to 1).button())
        assertEquals(Triple(HabitWidgetAction.SAVE_ENTRY, "1", "Add 1"), loadActive(water, 23 to 7).button())
        assertEquals(
            Triple(HabitWidgetAction.OPEN_TODAY, "Done", "Done, open today's entry"),
            loadActive(water, 23 to 8).button(),
        )
        assertEquals(Triple(HabitWidgetAction.LOG_AMOUNT, "Log", "Log"), loadActive(run, 23 to 5).button())
    }

    @Test
    fun describesItselfToScreenReaders() {
        assertEquals("Water, 3 / 8 glasses", load(water, 23 to 3).description)
        assertEquals(
            "Water, Archived. Tap to restore it.",
            load(water.archive(Instant.fromEpochSeconds(0)), 23 to 3).description,
        )
        assertEquals(
            "Habit deleted, Tap to choose another one.",
            runBlocking { loadWidgetWithoutHabit(wasDeleted = true) }.description,
        )
        assertEquals(
            "Choose a habit, Tap to show it here.",
            runBlocking { loadWidgetWithoutHabit(wasDeleted = false) }.description,
        )
    }
}
