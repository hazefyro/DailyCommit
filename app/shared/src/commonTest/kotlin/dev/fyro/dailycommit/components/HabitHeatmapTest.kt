package dev.fyro.dailycommit.components

import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HabitHeatmapTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun everyPastDayWithoutAnEntryIsEmpty() {
        val habit = Habit(name = "Read")
        val grid = habit.grid(listOf(entry(habit, 18)))

        assertEquals(LocalDate(2026, 12, 14), grid.weeks.first().monday)
        assertEquals("....X..", grid.marks(0))
        assertEquals("...    ", grid.marks(1))
        assertTrue(grid.weeks.none { it.isGoalMet })
        assertEquals("Last 2 weeks: 1 day with an entry", grid.description())
    }

    @Test
    fun weeklyGoalMarksTheWholeWeek() {
        val habit = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))
        val entries = listOf(14, 16, 19, 21, 22).map { entry(habit, it) }
        val grid = habit.grid(entries)

        assertEquals("X.X..X.", grid.marks(0))
        assertTrue(grid.weeks[0].isGoalMet)
        assertEquals("XX.    ", grid.marks(1))
        assertFalse(grid.weeks[1].isGoalMet)
        assertEquals("Last 2 weeks: 5 days with an entry, weekly goal met once", grid.description())
    }

    @Test
    fun partialDaysDoNotCountTowardsTheWeeklyGoal() {
        val habit =
            Habit(
                name = "Run",
                type = HabitType.COUNT,
                targetValue = Fixed.of(4),
                frequency = HabitFrequency.Weekly(2),
            )
        val entries = listOf(entry(habit, 14, value = 4), entry(habit, 15, value = 1))
        val week = habit.grid(entries).weeks.first()

        assertEquals(listOf(1.0, 0.25), week.days.take(2).map { it.progress })
        assertFalse(week.isGoalMet)
    }

    @Test
    fun habitWithoutGoalHasNoGoalWeeks() {
        val habit = Habit(name = "Swim", frequency = HabitFrequency.None)
        val grid = habit.grid((14..20).map { entry(habit, it) })

        assertEquals("XXXXXXX", grid.marks(0))
        assertEquals("...    ", grid.marks(1))
        assertTrue(grid.weeks.none { it.isGoalMet })
    }

    @Test
    fun weekCountFillsTheWidth() {
        assertEquals(24, weeksThatFit(326.dp, cell = 11.dp, gap = 2.7.dp))
        assertEquals(29, weeksThatFit(448.dp, cell = 13.dp, gap = 2.5.dp))
        assertEquals(1, weeksThatFit(0.dp, cell = 11.dp, gap = 2.7.dp))
    }

    private fun Habit.grid(completions: List<HabitCompletion>) = heatmap(dailyTotals(completions), today, weekCount = 2)

    private fun HabitHeatmap.marks(week: Int): String =
        weeks[week]
            .days
            .map { day ->
                when (day.mark) {
                    HeatmapMark.ENTRY -> 'X'
                    HeatmapMark.EMPTY -> '.'
                    HeatmapMark.FUTURE -> ' '
                }
            }.joinToString("")

    private fun entry(
        habit: Habit,
        day: Int,
        value: Int = 1,
    ) = HabitCompletion(habitId = habit.id, date = LocalDate(2026, 12, day), value = Fixed.of(value))
}
