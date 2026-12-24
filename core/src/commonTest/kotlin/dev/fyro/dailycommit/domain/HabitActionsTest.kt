package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HabitActionsTest {
    private val today = LocalDate(2026, 12, 20)
    private val t1 = Instant.parse("2026-12-20T09:41:00Z")
    private val t2 = Instant.parse("2026-12-20T12:15:00Z")
    private val t3 = Instant.parse("2026-12-20T14:00:00Z")

    @Test
    fun toggleBooleanCompletionAddsAndSoftDeletesEntries() {
        val habit = Habit(name = "Daily Commit", type = HabitType.BOOLEAN)

        val afterFirstToggle = emptyList<HabitCompletion>().toggleBooleanCompletion(habit, today, at = t1)
        assertEquals(Fixed.ONE, habit.dailyTotals(afterFirstToggle)[today])
        assertEquals(t1, habit.lastCompletionAt(afterFirstToggle, today))

        val afterSecondToggle = afterFirstToggle.toggleBooleanCompletion(habit, today, at = t2)
        assertNull(habit.dailyTotals(afterSecondToggle)[today])
        assertNull(habit.lastCompletionAt(afterSecondToggle, today))
        assertEquals(t2, afterSecondToggle.single().deletedAt)

        val afterThirdToggle = afterSecondToggle.toggleBooleanCompletion(habit, today, at = t3)
        assertEquals(t3, habit.lastCompletionAt(afterThirdToggle, today))
        assertEquals(afterFirstToggle.single().id, afterThirdToggle.single().id)
    }

    @Test
    fun recordAndUndoLatestCompletionPreserveEarlierEntries() {
        val water = Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")

        val afterTwoLogs =
            emptyList<HabitCompletion>()
                .recordCompletion(water, today, value = Fixed.of(2), note = "  Morning  ", at = t1)
                .recordCompletion(water, today, value = Fixed.of(3), note = "   ", at = t2)

        assertEquals(Fixed.of(5), water.dailyTotals(afterTwoLogs)[today])
        assertEquals(t2, water.lastCompletionAt(afterTwoLogs, today))
        assertEquals("Morning", afterTwoLogs[0].note)
        assertNull(afterTwoLogs[1].note)

        val afterUndo = afterTwoLogs.undoLatestCompletion(water, today, at = t3)
        assertEquals(Fixed.of(2), water.dailyTotals(afterUndo)[today])
        assertEquals(t1, water.lastCompletionAt(afterUndo, today))
        assertNull(afterUndo[0].deletedAt)
        assertEquals(t3, afterUndo[1].deletedAt)
    }

    @Test
    fun replaceDaySoftDeletesOnlyTheEntriesOfThatDay() {
        val water = Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        val yesterday = LocalDate(2026, 12, 19)
        val before =
            emptyList<HabitCompletion>()
                .recordCompletion(water, yesterday, value = Fixed.of(7), at = t1)
                .recordCompletion(water, today, value = Fixed.of(2), note = "Morning", at = t1)
                .recordCompletion(water, today, value = Fixed.of(3), at = t2)

        val replaced = before.replaceDay(water, today, total = Fixed.of(4), note = " Fixed ", at = t3)

        assertEquals(mapOf(yesterday to Fixed.of(7), today to Fixed.of(4)), water.dailyTotals(replaced))
        assertEquals(listOf(null, t3, t3, null), replaced.map { it.deletedAt })
        assertEquals("Fixed", replaced.last().note)
        assertEquals(replaced.take(3), replaced.replaceDay(water, today, Fixed.ZERO, at = t3).take(3))
        assertEquals(setOf(yesterday), water.dailyTotals(replaced.replaceDay(water, today, Fixed.ZERO, at = t3)).keys)
    }

    @Test
    fun correctingADayAgainUpdatesTheSameEntry() {
        val water = Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        val empty = emptyList<HabitCompletion>()
        val corrected = empty.replaceDay(water, today, Fixed.of(4), note = "First", at = t1)
        val cleared = corrected.replaceDay(water, today, Fixed.ZERO, at = t2)
        val restored = cleared.replaceDay(water, today, Fixed.of(6), at = t3)

        assertEquals(corrected.single().id, cleared.single().id)
        assertEquals(t2, cleared.single().deletedAt)
        assertEquals(corrected.single().id, restored.single().id)
        assertEquals(mapOf(today to Fixed.of(6)), water.dailyTotals(restored))
        assertEquals(cleared, cleared.replaceDay(water, today, Fixed.ZERO, at = t3))
        assertEquals(empty, empty.replaceDay(water, today, Fixed.ZERO, at = t1))
    }

    @Test
    fun changesAreLaterThanTheReplacedVersionWhenTheClockIsBehind() {
        val water = Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        val logged = emptyList<HabitCompletion>().recordCompletion(water, today, at = t3)
        assertEquals(t3 + 1.nanoseconds, logged.undoLatestCompletion(water, today, at = t1).single().updatedAt)

        val corrected = logged.replaceDay(water, today, Fixed.of(4), at = t1)
        assertEquals(listOf(t3 + 1.nanoseconds, t1), corrected.map { it.updatedAt })

        val again = corrected.replaceDay(water, today, Fixed.of(5), at = t1)
        assertEquals(t1 + 1.nanoseconds, again.last().updatedAt)
    }

    @Test
    fun rejectsRecordingTogglingOrUndoingArchivedAndDeletedHabits() {
        val archived = Habit(name = "Archived").archive(t1)
        val deleted = Habit(name = "Deleted").delete(t1)
        val countHabit = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8))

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

    @Test
    fun rejectsRecordingCompletionThatWouldOverflowDailyTotal() {
        val habit = Habit(name = "Steps", type = HabitType.MEASURABLE, targetValue = Fixed.of(10_000))
        val hugeAmount = Fixed.parse("50000000000000000")

        val afterFirst = emptyList<HabitCompletion>().recordCompletion(habit, today, value = hugeAmount, at = t1)
        assertEquals(hugeAmount, habit.dailyTotals(afterFirst)[today])

        assertFailsWith<IllegalArgumentException> {
            afterFirst.recordCompletion(habit, today, value = hugeAmount, at = t2)
        }
    }

    @Test
    fun reorderHabitsUpdatesOnlyChangedActiveHabitsAndSkipsArchivedSlots() {
        val first = Habit(name = "First", sortOrder = 0, createdAt = t1)
        val archived = Habit(name = "Archived", sortOrder = 1, createdAt = t1).archive(t1)
        val third = Habit(name = "Third", sortOrder = 2, createdAt = t1)
        val fourth = Habit(name = "Fourth", sortOrder = 3, createdAt = t1)
        val deleted = Habit(name = "Deleted", sortOrder = 0, createdAt = t1).delete(t1)

        val reordered =
            listOf(first, archived, third, fourth, deleted)
                .reorderHabits(listOf(first.id, fourth.id, third.id), at = t2)

        assertEquals(listOf(first.id, fourth.id, third.id), reordered.activeHabits().map(Habit::id))
        assertEquals(listOf(0, 2, 3), reordered.activeHabits().map(Habit::sortOrder))
        // First stayed at sortOrder 0, so its updatedAt did not change.
        assertEquals(t1, reordered.single { it.id == first.id }.updatedAt)
        assertEquals(t2, reordered.single { it.id == fourth.id }.updatedAt)
        assertEquals(t2, reordered.single { it.id == third.id }.updatedAt)
        // Archived and deleted habits were untouched.
        assertEquals(archived, reordered.single { it.id == archived.id })
        assertEquals(deleted, reordered.single { it.id == deleted.id })

        // Restoring the archived habit places it back into its reserved slot without colliding.
        val afterRestore = reordered.map { if (it.id == archived.id) it.unarchive(t3) else it }
        assertEquals(listOf(first.id, archived.id, fourth.id, third.id), afterRestore.activeHabits().map(Habit::id))
        assertEquals(listOf(0, 1, 2, 3), afterRestore.activeHabits().map(Habit::sortOrder))
    }

    @Test
    fun reorderHabitsAppendsUnlistedActiveHabitsAndIgnoresUnknownIds() {
        val a = Habit(name = "A", sortOrder = 0, createdAt = t1)
        val b = Habit(name = "B", sortOrder = 1, createdAt = t1)
        val c = Habit(name = "C", sortOrder = 2, createdAt = t1)

        val reordered = listOf(a, b, c).reorderHabits(listOf(c.id, Uuid.generateV7()), at = t2)

        assertEquals(listOf(c.id, a.id, b.id), reordered.activeHabits().map(Habit::id))
        assertEquals(emptyList(), emptyList<Habit>().reorderHabits(listOf(a.id), at = t2))
        assertFailsWith<IllegalArgumentException> {
            listOf(a, b).reorderHabits(listOf(a.id, a.id), at = t2)
        }
    }
}
