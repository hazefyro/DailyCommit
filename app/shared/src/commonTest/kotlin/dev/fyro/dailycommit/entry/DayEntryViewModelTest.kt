package dev.fyro.dailycommit.entry

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.today.TodayViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class DayEntryViewModelTest {
    private val today = LocalDate(2026, 12, 23)
    private val yesterday = LocalDate(2026, 12, 22)
    private val t1 = Instant.parse("2026-12-22T08:00:00Z")
    private val t2 = Instant.parse("2026-12-22T18:00:00Z")
    private val now = Instant.parse("2026-12-23T12:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), createdAt = t1)
    private val meditate = Habit(name = "Meditate", createdAt = t1)
    private val entries =
        listOf(
            entry(Fixed.of(2), yesterday, "Morning", t1),
            entry(Fixed.of(1), yesterday, null, t1),
            entry(Fixed.of(3), yesterday, "Evening", t2),
            entry(Fixed.of(5), today, "Other day", now),
        )
    private val repository = InMemoryHabitRepository(listOf(water, meditate), entries)

    @Test
    fun opensADayWithItsTotalAndAllNotes() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(repository)

            viewModel.open(water.id, yesterday)
            assertEquals(
                DayEntryUiState(habit = water, date = yesterday, total = Fixed.of(6), note = "Morning\nEvening"),
                viewModel.uiState.value,
            )

            viewModel.open(meditate.id, today)
            assertEquals(DayEntryUiState(meditate, today, Fixed.ZERO, ""), viewModel.uiState.value)

            viewModel.dismiss()
            viewModel.open(water.id, LocalDate(2026, 12, 24))
            assertNull(viewModel.uiState.value)
        }

    @Test
    fun savedDayUpdatesTodayRightAway() =
        runTest(UnconfinedTestDispatcher()) {
            val todayViewModel =
                TodayViewModel(
                    repository = repository,
                    todayProvider = { today },
                    clock = clock,
                    scope = backgroundScope,
                    calculationContext = EmptyCoroutineContext,
                )
            val viewModel = viewModel(repository)
            assertEquals(0, todayItem(todayViewModel).streak?.longest)

            viewModel.open(water.id, yesterday)
            viewModel.save(total = Fixed.of(8), note = "Morning\nEvening\nNight")

            assertNull(viewModel.uiState.value)
            assertEquals(1, todayItem(todayViewModel).streak?.longest)
            val saved = repository.getCompletions(water.id, yesterday).single()
            assertEquals(Fixed.of(8), saved.value)
            assertEquals("Morning\nEvening\nNight", saved.note)
        }

    @Test
    fun savingWithoutChangesKeepsTheEntries() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(repository)

            viewModel.open(water.id, yesterday)
            viewModel.save(total = Fixed.of(6), note = "Morning\nEvening")

            assertNull(viewModel.uiState.value)
            assertEquals(entries, repository.exportData().completions)
        }

    @Test
    fun closesOnlyAfterTheChangeIsStoredAndKeepsADayOpenedMeanwhile() =
        runTest(UnconfinedTestDispatcher()) {
            val gate = CompletableDeferred<Unit>()
            val viewModel = viewModel(SlowRepository(repository, gate))

            viewModel.open(water.id, yesterday)
            viewModel.save(total = Fixed.ZERO, note = "")
            assertNotNull(viewModel.uiState.value)
            viewModel.open(meditate.id, today)

            gate.complete(Unit)
            assertEquals(meditate, viewModel.uiState.value?.habit)
            assertEquals(emptyList(), repository.getCompletions(water.id, yesterday))
            assertEquals(listOf(entries.last()), repository.getCompletions(water.id, today))
        }

    private fun entry(
        value: Fixed,
        date: LocalDate,
        note: String?,
        at: Instant,
    ) = HabitCompletion(habitId = water.id, value = value, date = date, note = note, createdAt = at)

    private fun todayItem(viewModel: TodayViewModel) =
        viewModel.uiState.value.habits
            .single { it.habit.id == water.id }

    private fun TestScope.viewModel(repository: HabitRepository) =
        DayEntryViewModel(
            repository = repository,
            todayProvider = { today },
            clock = clock,
            scope = backgroundScope,
        )

    private class SlowRepository(
        private val delegate: HabitRepository,
        private val gate: CompletableDeferred<Unit>,
    ) : HabitRepository by delegate {
        override suspend fun replaceDay(
            habitId: Uuid,
            date: LocalDate,
            total: Fixed,
            note: String?,
            at: Instant,
        ) {
            gate.await()
            delegate.replaceDay(habitId, date, total, note, at)
        }
    }
}
