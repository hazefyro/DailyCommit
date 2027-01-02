package dev.fyro.dailycommit.form

import dev.fyro.dailycommit.details.HabitDetailsViewModel
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HabitEditorViewModelTest {
    private val now = Instant.parse("2026-12-21T12:00:00Z")
    private val water =
        Habit(
            name = "Water",
            type = HabitType.COUNT,
            targetValue = Fixed.of(8),
            unit = "glasses",
            createdAt = Instant.parse("2026-12-10T12:00:00Z"),
        )
    private val entry = HabitCompletion(habitId = water.id, date = LocalDate(2026, 12, 20), value = Fixed.of(5))
    private val repository =
        InMemoryHabitRepository(initialHabits = listOf(water), initialCompletions = listOf(entry))

    @Test
    fun saveKeepsIdentityAndEntries() =
        runTest(UnconfinedTestDispatcher()) {
            val editor = editor(backgroundScope)
            editor.edit(water.id)

            editor.save(HabitDraft.of(water).copy(name = "Tea", targetText = "5", unit = "cups"))

            assertEquals(
                water.copy(name = "Tea", targetValue = Fixed.of(5), unit = "cups", updatedAt = now),
                repository.getHabit(water.id),
            )
            assertEquals(listOf(entry), repository.getCompletions(water.id, entry.date))
            assertEquals(HabitEditorUiState(), editor.uiState.value)
        }

    @Test
    fun changingTheTypeKeepsEntries() =
        runTest(UnconfinedTestDispatcher()) {
            val editor = editor(backgroundScope)
            editor.edit(water.id)

            editor.save(HabitDraft.of(water).copy(type = HabitType.BOOLEAN))

            assertEquals(
                water.copy(type = HabitType.BOOLEAN, targetValue = Fixed.ONE, unit = null, updatedAt = now),
                repository.getHabit(water.id),
            )
            assertEquals(listOf(entry), repository.getCompletions(water.id, entry.date))
        }

    @Test
    fun cancelChangesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            val editor = editor(backgroundScope)
            editor.edit(water.id)
            assertEquals(water.id, editor.uiState.value.editedHabitId)

            editor.cancel()
            editor.save(HabitDraft.of(water).copy(name = "Tea"))
            editor.archive()
            editor.delete()

            assertEquals(HabitEditorUiState(), editor.uiState.value)
            assertEquals(water, repository.getHabit(water.id))
        }

    @Test
    fun archiveClosesDetailsAndCanBeUndone() =
        runTest(UnconfinedTestDispatcher()) {
            val details =
                HabitDetailsViewModel(
                    repository = repository,
                    scope = backgroundScope,
                    calculationContext = EmptyCoroutineContext,
                )
            val editor = editor(backgroundScope)
            details.open(water.id)
            editor.edit(water.id)

            editor.archive()
            assertNull(details.uiState.value)
            assertEquals(HabitEditorUiState(archivedHabitId = water.id), editor.uiState.value)
            assertEquals(now, repository.getHabit(water.id)?.archivedAt)

            editor.undoArchive()
            assertNull(details.uiState.value)
            assertEquals(HabitEditorUiState(), editor.uiState.value)
            // Archived and restored at the same moment, but every change still has a later update time
            assertEquals(water.copy(updatedAt = now + 1.nanoseconds), repository.getHabit(water.id))
            assertEquals(listOf(entry), repository.getCompletions(water.id, entry.date))
        }

    @Test
    fun archiveStaysWhenUndoIsDismissed() =
        runTest(UnconfinedTestDispatcher()) {
            val editor = editor(backgroundScope)
            editor.edit(water.id)
            editor.archive()

            editor.dismissArchived()
            editor.undoArchive()

            assertEquals(true, repository.getHabit(water.id)?.isArchived)
        }

    @Test
    fun deleteClosesDetails() =
        runTest(UnconfinedTestDispatcher()) {
            val details =
                HabitDetailsViewModel(
                    repository = repository,
                    scope = backgroundScope,
                    calculationContext = EmptyCoroutineContext,
                )
            val editor = editor(backgroundScope)
            details.open(water.id)
            assertNotNull(details.uiState.value)
            editor.edit(water.id)

            editor.delete()

            assertNull(details.uiState.value)
            assertNull(repository.getHabit(water.id))
            assertEquals(HabitEditorUiState(), editor.uiState.value)
        }

    private fun editor(scope: CoroutineScope) =
        HabitEditorViewModel(
            repository = repository,
            clock =
                object : Clock {
                    override fun now(): Instant = this@HabitEditorViewModelTest.now
                },
            scope = scope,
        )
}
