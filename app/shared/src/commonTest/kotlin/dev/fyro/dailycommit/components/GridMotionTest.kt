package dev.fyro.dailycommit.components

import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GridMotionTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 23)
    private val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(4))
    private val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))

    @Test
    fun nothingMovesWithoutANewEntryToday() {
        val grid = water.grid(23)

        val yesterday = water.heatmap(emptyMap(), today = LocalDate(2026, 12, 22), weekCount = 2)

        for (previous in listOf(null, grid, water.grid(22, 23), yesterday)) {
            val motion = grid.motionSince(previous)
            assertEquals(0, motion.durationMillis)
            assertEquals(1f, motion.todayScale(0f))
            assertEquals(1f, motion.goalColumnFraction(0f))
            assertEquals(1f, motion.cellScale(1, 0, 300f))
        }
    }

    @Test
    fun firstEntryGrowsFromNothingAndLaterOnesBounce() {
        val first = water.grid(23).motionSince(water.grid())
        assertEquals(0f, first.todayScale(0f))
        assertTrue(first.todayScale(60f) > 1f)
        assertEquals(1f, first.todayScale(first.durationMillis.toFloat()))

        val second = water.grid(23, 23).motionSince(water.grid(23))
        assertEquals(0.75f, second.todayScale(0f))
        assertEquals(0.5, second.todayProgress)
        assertEquals(1f, second.todayScale(second.durationMillis.toFloat()))
    }

    @Test
    fun removedEntryShrinksWithoutEffects() {
        val removed = gym.grid(21, 22).motionSince(gym.grid(21, 22, 23))

        assertEquals(1.0, removed.todayProgress)
        assertEquals(1f, removed.todayScale(0f))
        assertEquals(0f, removed.todayScale(removed.durationMillis.toFloat()))
        assertEquals(1f, removed.cellScale(1, 0, 60f))

        val lowered = water.grid(23).motionSince(water.grid(23, 23))
        assertEquals(0, lowered.durationMillis)
        assertEquals(0.25, lowered.todayProgress)
    }

    @Test
    fun weeklyGoalFillsItsColumnAndRipples() {
        val motion = gym.grid(21, 22, 23).motionSince(gym.grid(21, 22))

        assertEquals(0f, motion.goalColumnFraction(170f))
        assertTrue(motion.goalColumnFraction(200f) in 0.01f..0.99f)
        assertRipplesAndSettles(motion)
        assertEquals(1f, motion.goalColumnFraction(motion.durationMillis.toFloat()))

        // The goal was already met, so one more day is an ordinary entry
        val extra = gym.copy(frequency = HabitFrequency.Weekly(2))
        assertEquals(1f, extra.grid(21, 22, 23).motionSince(extra.grid(21, 22)).goalColumnFraction(0f))
    }

    @Test
    fun fullStreakWeekRipplesOnce() {
        val before = water.grid(23, 23, 23)
        val full = water.grid(23, 23, 23, 23).copy(isFullStreakWeek = true)

        assertRipplesAndSettles(full.motionSince(before))
        assertEquals(1f, full.motionSince(before.copy(isFullStreakWeek = true)).cellScale(1, 0, 300f))
    }

    private fun assertRipplesAndSettles(motion: GridMotion) {
        val end = motion.durationMillis.toFloat()
        for (weeksAway in 0..8) {
            for (daysAway in -6..6) {
                assertEquals(1f, motion.cellScale(weeksAway, daysAway, 0f))
                assertEquals(1f, motion.cellScale(weeksAway, daysAway, end))
            }
        }

        fun smallest(weeksAway: Int) = (0..end.toInt()).minOf { motion.cellScale(weeksAway, 0, it.toFloat()) }
        assertTrue(smallest(1) < smallest(5))
        assertTrue(smallest(5) < 1f)
        assertEquals(1f, smallest(6))
        assertEquals(1f, smallest(0))
    }

    private fun Habit.grid(vararg days: Int) =
        heatmap(
            totals = dailyTotals(days.map { HabitCompletion(habitId = id, date = LocalDate(2026, 12, it)) }),
            today = today,
            weekCount = 2,
        )
}
