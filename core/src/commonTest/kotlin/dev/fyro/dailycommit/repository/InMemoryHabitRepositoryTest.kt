package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class InMemoryHabitRepositoryTest {
    private val today = LocalDate(2026, 12, 21)
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00Z")
    private val t3 = Instant.parse("2026-12-21T10:00:00Z")

    @Test
    fun rejectsDuplicateInitialHabitIds() {
        val habit = Habit(name = "Meditate", createdAt = t1)
        assertFailsWith<IllegalArgumentException> {
            InMemoryHabitRepository(initialHabits = listOf(habit, habit.copy(name = "Duplicate")))
        }
    }

    @Test
    fun copiesInitialListsDefensively() =
        runTest {
            val habit = Habit(name = "Meditate", createdAt = t1)
            val completion = HabitCompletion(habitId = habit.id, value = Fixed.ONE, date = today, createdAt = t1)
            val externalHabits = mutableListOf(habit)
            val externalCompletions = mutableListOf(completion)

            val repo =
                InMemoryHabitRepository(
                    initialHabits = externalHabits,
                    initialCompletions = externalCompletions,
                )

            externalHabits.add(habit.copy(name = "Mutated duplicate"))
            externalHabits.add(Habit(name = "Injected", createdAt = t2))
            externalCompletions.clear()

            assertEquals(listOf(habit), repo.observeHabits().first())
            assertEquals(listOf(completion), repo.observeCompletions().first())
        }

    @Test
    fun savesUpdatesAndQueriesHabits() =
        runTest {
            val repo = InMemoryHabitRepository()
            assertTrue(repo.observeHabits().first().isEmpty())
            assertTrue(repo.observeCompletions().first().isEmpty())

            val habit = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(30), unit = "pages")
            repo.saveHabit(habit)

            assertEquals(habit, repo.getHabit(habit.id))
            assertEquals(listOf(habit), repo.observeHabits().first())

            val edited = habit.edit(name = "Read Book", targetValue = Fixed.of(40), at = t2)
            repo.saveHabit(edited)

            assertEquals(edited, repo.getHabit(habit.id))
            assertEquals(listOf(edited), repo.observeHabits().first())
        }

    @Test
    fun archivesUnarchivesAndSoftDeletesHabits() =
        runTest {
            val habit = Habit(name = "Daily Commit", createdAt = t1)
            val repo = InMemoryHabitRepository(initialHabits = listOf(habit))
            val missingId = Uuid.generateV7()

            // No-op for missing IDs
            repo.archiveHabit(missingId, at = t2)
            repo.unarchiveHabit(missingId, at = t2)
            repo.deleteHabit(missingId, at = t2)
            assertEquals(1, repo.observeHabits().first().size)

            repo.archiveHabit(habit.id, at = t2)
            assertTrue(assertNotNull(repo.getHabit(habit.id)).isArchived)

            repo.unarchiveHabit(habit.id, at = t3)
            assertTrue(assertNotNull(repo.getHabit(habit.id)).isActive)

            repo.deleteHabit(habit.id, at = t3)
            assertNull(repo.getHabit(habit.id))
            assertTrue(repo.observeHabits().first().isEmpty())
        }

    @Test
    fun togglesBooleanAndRecordsCountAndUndoesLatestCompletion() =
        runTest {
            val boolHabit = Habit(name = "Meditate", type = HabitType.BOOLEAN, createdAt = t1)
            val countHabit =
                Habit(
                    name = "Water",
                    type = HabitType.COUNT,
                    targetValue = Fixed.of(8),
                    unit = "glasses",
                    createdAt = t1,
                )
            val repo = InMemoryHabitRepository(initialHabits = listOf(boolHabit, countHabit))

            assertTrue(repo.toggleBooleanCompletion(boolHabit.id, today, at = t1))
            assertEquals(1, repo.observeCompletions().first().size)

            assertFalse(repo.toggleBooleanCompletion(boolHabit.id, today, at = t2))
            assertTrue(repo.observeCompletions().first().isEmpty())

            val first = repo.recordCompletion(countHabit.id, today, value = Fixed.of(2), note = "Morning", at = t1)
            val second = repo.recordCompletion(countHabit.id, today, value = Fixed.of(3), at = t2)
            assertEquals(Fixed.of(2), first.value)
            assertEquals("Morning", first.note)
            assertEquals(Fixed.of(3), second.value)
            assertEquals(2, repo.observeCompletions().first().size)

            assertTrue(repo.undoLatestCompletion(countHabit.id, today, at = t3))
            assertEquals(listOf(first), repo.observeCompletions().first())

            assertTrue(repo.undoLatestCompletion(countHabit.id, today, at = t3))
            assertTrue(repo.observeCompletions().first().isEmpty())

            assertFalse(repo.undoLatestCompletion(countHabit.id, today, at = t3))
        }

    @Test
    fun throwsForMissingOrInvalidHabitOperations() =
        runTest {
            val countHabit = Habit(name = "Pushups", type = HabitType.COUNT, targetValue = Fixed.of(20), createdAt = t1)
            val repo = InMemoryHabitRepository(initialHabits = listOf(countHabit))
            val missingId = Uuid.generateV7()

            assertFailsWith<NoSuchElementException> {
                repo.recordCompletion(missingId, today, at = t1)
            }
            assertFailsWith<NoSuchElementException> {
                repo.toggleBooleanCompletion(missingId, today, at = t1)
            }
            assertFailsWith<NoSuchElementException> {
                repo.undoLatestCompletion(missingId, today, at = t1)
            }
            assertFailsWith<IllegalArgumentException> {
                repo.toggleBooleanCompletion(countHabit.id, today, at = t1)
            }

            repo.archiveHabit(countHabit.id, at = t2)
            assertFailsWith<IllegalArgumentException> {
                repo.recordCompletion(countHabit.id, today, at = t3)
            }
        }
}
