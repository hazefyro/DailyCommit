package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class DailySummaryTest {
    private val today = LocalDate(2026, 12, 20)
    private val timestamp = Instant.parse("2026-12-20T09:00:00Z")

    @Test
    fun countsOnlyActiveHabitsAndUsesDecimalGoalPrecision() {
        val dailyCommit = Habit(name = "Daily Commit", icon = HabitIcon.TERMINAL, color = HabitColor.EMERALD)
        val hydrate =
            Habit(
                name = "Hydrate",
                type = HabitType.MEASURABLE,
                targetValue = 0.8,
                unit = "L",
                icon = HabitIcon.DROPLET,
                color = HabitColor.BLUE,
            )
        val read =
            Habit(
                name = "Read Book",
                type = HabitType.MEASURABLE,
                targetValue = 100.0,
                unit = "pages",
                icon = HabitIcon.BOOK_OPEN,
                color = HabitColor.VIOLET,
            )
        val archived = Habit(name = "Archived habit").archive(timestamp)
        val deleted = Habit(name = "Deleted habit").delete(timestamp)

        val completions =
            listOf(
                HabitCompletion(habitId = dailyCommit.id, value = 1.0, date = today),
                HabitCompletion(habitId = hydrate.id, value = 0.1, date = today),
                HabitCompletion(habitId = hydrate.id, value = 0.7, date = today),
                HabitCompletion(habitId = read.id, value = 40.0, date = today),
                HabitCompletion(habitId = archived.id, value = 1.0, date = today),
                HabitCompletion(habitId = deleted.id, value = 1.0, date = today),
            )

        val summary = listOf(dailyCommit, hydrate, read, archived, deleted).dailySummary(completions, today)

        assertEquals(today, summary.date)
        assertEquals(2, summary.completedCount)
        assertEquals(3, summary.totalCount)
        assertEquals(setOf(dailyCommit.id, hydrate.id), summary.completedHabitIds)
        assertFalse(summary.isAllCompleted)
    }

    @Test
    fun handlesEmptyActiveListAndFullCompletion() {
        val emptySummary = emptyList<Habit>().dailySummary(emptyList(), today)
        assertEquals(0, emptySummary.completedCount)
        assertEquals(0, emptySummary.totalCount)
        assertEquals(0.0, emptySummary.completionRate)
        assertFalse(emptySummary.isAllCompleted)

        val habit = Habit(name = "Daily Commit")
        val fullSummary =
            listOf(habit).dailySummary(
                listOf(HabitCompletion(habitId = habit.id, date = today)),
                today,
            )
        assertEquals(1.0, fullSummary.completionRate)
        assertTrue(fullSummary.isAllCompleted)
    }

    @Test
    fun doesNotMarkUnloggedTinyTargetHabitAsCompleted() {
        val microHabit =
            Habit(
                name = "Micro target",
                type = HabitType.MEASURABLE,
                targetValue = 1e-10,
                color = HabitColor.EMERALD,
            )

        val summary = listOf(microHabit).dailySummary(emptyList(), today)

        assertEquals(0, summary.completedCount)
        assertEquals(1, summary.totalCount)
        assertEquals(emptySet(), summary.completedHabitIds)
        assertFalse(summary.isAllCompleted)

        val completedSummary =
            listOf(microHabit).dailySummary(
                listOf(HabitCompletion(habitId = microHabit.id, value = 1e-10, date = today)),
                today,
            )
        assertEquals(1, completedSummary.completedCount)
        assertEquals(setOf(microHabit.id), completedSummary.completedHabitIds)
        assertTrue(completedSummary.isAllCompleted)
    }
}
