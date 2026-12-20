package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class HabitActionsTest {
    private val today = LocalDate(2026, 12, 20)
    private val t1 = Instant.parse("2026-12-20T09:41:00Z")
    private val t2 = Instant.parse("2026-12-20T12:15:00Z")
    private val t3 = Instant.parse("2026-12-20T14:00:00Z")

    @Test
    fun toggleBooleanCompletionAddsAndSoftDeletesEntries() {
        val habit = Habit(name = "Daily Commit", type = HabitType.BOOLEAN)

        val afterFirstToggle = emptyList<HabitCompletion>().toggleBooleanCompletion(habit, today, at = t1)
        assertEquals(1.0, habit.dailyTotals(afterFirstToggle)[today])
        assertEquals(t1, habit.lastCompletionAt(afterFirstToggle, today))

        val afterSecondToggle = afterFirstToggle.toggleBooleanCompletion(habit, today, at = t2)
        assertNull(habit.dailyTotals(afterSecondToggle)[today])
        assertNull(habit.lastCompletionAt(afterSecondToggle, today))
        assertEquals(t2, afterSecondToggle.single().deletedAt)
    }

    @Test
    fun recordAndUndoLatestCompletionPreserveEarlierEntries() {
        val water = Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = 8.0, unit = "glasses")

        val afterTwoLogs =
            emptyList<HabitCompletion>()
                .recordCompletion(water, today, value = 2.0, note = "  Morning  ", at = t1)
                .recordCompletion(water, today, value = 3.0, note = "   ", at = t2)

        assertEquals(5.0, water.dailyTotals(afterTwoLogs)[today])
        assertEquals(t2, water.lastCompletionAt(afterTwoLogs, today))
        assertEquals("Morning", afterTwoLogs[0].note)
        assertNull(afterTwoLogs[1].note)

        val afterUndo = afterTwoLogs.undoLatestCompletion(water, today, at = t3)
        assertEquals(2.0, water.dailyTotals(afterUndo)[today])
        assertEquals(t1, water.lastCompletionAt(afterUndo, today))
        assertNull(afterUndo[0].deletedAt)
        assertEquals(t3, afterUndo[1].deletedAt)
    }

    @Test
    fun rejectsRecordingOrTogglingArchivedAndDeletedHabits() {
        val archived = Habit(name = "Archived").archive(t1)
        val deleted = Habit(name = "Deleted").delete(t1)
        val countHabit = Habit(name = "Water", type = HabitType.COUNT, targetValue = 8.0)

        assertFailsWith<IllegalArgumentException> {
            emptyList<HabitCompletion>().recordCompletion(archived, today, at = t2)
        }
        assertFailsWith<IllegalArgumentException> {
            emptyList<HabitCompletion>().recordCompletion(deleted, today, at = t2)
        }
        assertFailsWith<IllegalArgumentException> {
            emptyList<HabitCompletion>().toggleBooleanCompletion(archived, today, at = t2)
        }
        assertFailsWith<IllegalArgumentException> {
            emptyList<HabitCompletion>().toggleBooleanCompletion(countHabit, today, at = t2)
        }
        assertFailsWith<IllegalArgumentException> {
            listOf(HabitCompletion(habitId = archived.id, date = today, createdAt = t1))
                .undoLatestCompletion(archived, today, at = t2)
        }
        assertFailsWith<IllegalArgumentException> {
            listOf(HabitCompletion(habitId = deleted.id, date = today, createdAt = t1))
                .undoLatestCompletion(deleted, today, at = t2)
        }
    }
}
