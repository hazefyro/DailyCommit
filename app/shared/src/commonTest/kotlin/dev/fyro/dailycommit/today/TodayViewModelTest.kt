package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    // Monday, December 21, 2026
    private val today = LocalDate(2026, 12, 21)
    private val fixedClock =
        object : Clock {
            override fun now(): Instant = Instant.parse("2026-12-21T12:00:00Z")
        }

    @Test
    fun showsLoadingInsteadOfEmptyUntilFirstData() =
        runTest(UnconfinedTestDispatcher()) {
            val firstLoad = CompletableDeferred<Unit>()
            val stored = InMemoryHabitRepository()
            val repo =
                object : HabitRepository by stored {
                    override fun observeHabits() = stored.observeHabits().onStart { firstLoad.await() }
                }
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isEmpty)

            firstLoad.complete(Unit)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(viewModel.uiState.value.isEmpty)
        }

    @Test
    fun startsEmptyAndCreatesHabitsWithIncrementalSortOrder() =
        runTest(UnconfinedTestDispatcher()) {
            val repo = InMemoryHabitRepository()
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isEmpty)
            assertEquals(0, viewModel.uiState.value.summary.totalCount)
            assertEquals(7, viewModel.uiState.value.weekDates.size)
            assertEquals(
                today,
                viewModel.uiState.value.weekDates
                    .first(),
            )

            viewModel.openCreateDialog()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isCreateDialogOpen)

            viewModel.createHabit(Habit(name = "Daily Commit", type = HabitType.BOOLEAN))
            viewModel.createHabit(
                Habit(name = "Drink Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses"),
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isCreateDialogOpen)
            assertEquals(listOf("Daily Commit", "Drink Water"), state.habits.map { it.habit.name })
            assertEquals(listOf(0, 1), state.habits.map { it.habit.sortOrder })
            assertEquals(2, state.summary.totalCount)
            assertEquals(0, state.summary.completedCount)
        }

    @Test
    fun quickActionTogglesBooleanAndIncrementsCount() =
        runTest(UnconfinedTestDispatcher()) {
            val boolHabit = Habit(name = "Commit", type = HabitType.BOOLEAN, sortOrder = 0)
            val countHabit =
                Habit(
                    name = "Water",
                    type = HabitType.COUNT,
                    targetValue = Fixed.of(2),
                    unit = "glasses",
                    sortOrder = 1,
                )
            val repo = InMemoryHabitRepository(initialHabits = listOf(boolHabit, countHabit))
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.onQuickAction(boolHabit)
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.habits[0]
                    .isCompletedToday,
            )
            assertEquals(1, viewModel.uiState.value.summary.completedCount)

            viewModel.onQuickAction(boolHabit)
            advanceUntilIdle()
            assertFalse(
                viewModel.uiState.value.habits[0]
                    .isCompletedToday,
            )
            assertEquals(0, viewModel.uiState.value.summary.completedCount)

            viewModel.onQuickAction(countHabit)
            advanceUntilIdle()
            val afterOne = viewModel.uiState.value.habits[1]
            assertEquals(Fixed.of(1), afterOne.todayTotal)
            assertFalse(afterOne.isCompletedToday)
            assertEquals(DayStatus.PARTIAL, afterOne.weekDays.first { it.isToday }.status)

            viewModel.onQuickAction(countHabit)
            advanceUntilIdle()
            val afterTwo = viewModel.uiState.value.habits[1]
            assertEquals(Fixed.of(2), afterTwo.todayTotal)
            assertTrue(afterTwo.isCompletedToday)
            assertEquals(1, viewModel.uiState.value.summary.completedCount)

            viewModel.onQuickAction(countHabit)
            advanceUntilIdle()
            assertEquals(
                Fixed.of(2),
                viewModel.uiState.value.habits[1]
                    .todayTotal,
            )
            assertNull(viewModel.uiState.value.errorMessage)
        }

    @Test
    fun measurableHabitLogsAndUndoesThroughCommitDialog() =
        runTest(UnconfinedTestDispatcher()) {
            val measureHabit =
                Habit(
                    name = "Read",
                    type = HabitType.MEASURABLE,
                    targetValue = Fixed.of(30),
                    unit = "pages",
                )
            val repo = InMemoryHabitRepository(initialHabits = listOf(measureHabit))
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.onQuickAction(measureHabit)
            advanceUntilIdle()
            val target = assertNotNull(viewModel.uiState.value.commitDialogTarget)
            assertEquals(measureHabit.id, target.habit.id)
            assertEquals(today, target.date)

            viewModel.commitEntry(measureHabit, today, Fixed.of(35), "Finished chapter")
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.commitDialogTarget)
            val afterLog = viewModel.uiState.value.habits[0]
            assertEquals(Fixed.of(35), afterLog.todayTotal)
            assertTrue(afterLog.isCompletedToday)
            assertEquals(1, viewModel.uiState.value.summary.completedCount)

            viewModel.undoLatestEntry(measureHabit, today)
            advanceUntilIdle()
            assertEquals(
                Fixed.ZERO,
                viewModel.uiState.value.habits[0]
                    .todayTotal,
            )
            assertEquals(0, viewModel.uiState.value.summary.completedCount)
        }

    @Test
    fun switchesLayouts() =
        runTest(UnconfinedTestDispatcher()) {
            val habit = Habit(name = "Run", type = HabitType.MEASURABLE, targetValue = Fixed.of(5), unit = "km")
            val repo = InMemoryHabitRepository(initialHabits = listOf(habit))
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.selectLayoutMode(TodayLayoutMode.WEEK)
            advanceUntilIdle()
            assertEquals(TodayLayoutMode.WEEK, viewModel.uiState.value.layoutMode)

            viewModel.selectLayoutMode(TodayLayoutMode.COMPACT)
            advanceUntilIdle()
            assertEquals(TodayLayoutMode.COMPACT, viewModel.uiState.value.layoutMode)
        }

    @Test
    fun weekShowsOnlyDaysThatCouldBeMissedAsMissed() =
        runTest(UnconfinedTestDispatcher()) {
            val thursday = LocalDate(2026, 12, 24)
            val new = Habit(name = "New", createdAt = Instant.parse("2026-12-24T08:00:00Z"), sortOrder = 0)
            val older = Habit(name = "Older", createdAt = Instant.parse("2026-12-22T08:00:00Z"), sortOrder = 1)
            val viewModel =
                TodayViewModel(
                    repository = InMemoryHabitRepository(initialHabits = listOf(new, older)),
                    todayProvider = { thursday },
                    clock = fixedClock,
                    timeZoneProvider = { TimeZone.UTC },
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            val (newDays, olderDays) =
                viewModel.uiState.value.habits.map { item ->
                    item.weekDays.filter { it.date <= thursday }.map { it.status }
                }
            assertEquals(List(4) { DayStatus.REST }, newDays)
            assertEquals(listOf(DayStatus.REST, DayStatus.MISSED, DayStatus.MISSED, DayStatus.REST), olderDays)
        }

    @Test
    fun formatsTodayDatesWeekAndCompactLabels() {
        val sunday = LocalDate(2026, 12, 20)
        assertEquals("Sunday, December 20", formatTodayDate(sunday))

        val week = weekDatesFor(sunday)
        assertEquals(7, week.size)
        assertEquals(LocalDate(2026, 12, 14), week.first())
        assertEquals(sunday, week.last())

        assertEquals("12d", formatStreakLength(12, StreakUnit.DAYS))
        assertEquals("3w", formatStreakLength(3, StreakUnit.WEEKS))

        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        assertNull(formatQuickActionLabel(water, isDone = false, wide = false))
        assertEquals("1 glasses", formatQuickActionLabel(water, isDone = false, wide = true))
        assertNull(formatQuickActionLabel(water, isDone = true, wide = true))

        val read = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(100), unit = "pages")
        assertEquals("Log", formatQuickActionLabel(read, isDone = false, wide = false))
        assertEquals("Log pages", formatQuickActionLabel(read, isDone = false, wide = true))
    }

    @Test
    fun refreshDateRebuildsStateAcrossMidnight() =
        runTest(UnconfinedTestDispatcher()) {
            var currentDay = today
            val habit = Habit(name = "Commit", type = HabitType.BOOLEAN)
            val repo = InMemoryHabitRepository(initialHabits = listOf(habit))
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { currentDay },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.onQuickAction(habit)
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.habits[0]
                    .isCompletedToday,
            )
            assertEquals(1, viewModel.uiState.value.summary.completedCount)

            currentDay = LocalDate(2026, 12, 22)
            viewModel.refreshDate()
            advanceUntilIdle()

            assertEquals(currentDay, viewModel.uiState.value.today)
            assertFalse(
                viewModel.uiState.value.habits[0]
                    .isCompletedToday,
            )
            assertEquals(0, viewModel.uiState.value.summary.completedCount)
        }

    @Test
    fun reportsOverflowErrorsWithoutCrashing() =
        runTest(UnconfinedTestDispatcher()) {
            val countHabit =
                Habit(
                    name = "Steps",
                    type = HabitType.COUNT,
                    // With a target, the quick action would stop there and never overflow.
                    targetValue = Fixed.ZERO,
                    sortOrder = 0,
                )
            val measureHabit = Habit(name = "Read", type = HabitType.MEASURABLE, sortOrder = 1)
            val maxCompletions =
                listOf(countHabit, measureHabit).map { habit ->
                    HabitCompletion(habitId = habit.id, value = Fixed(Long.MAX_VALUE), date = today)
                }
            val repo =
                InMemoryHabitRepository(
                    initialHabits = listOf(countHabit, measureHabit),
                    initialCompletions = maxCompletions,
                )
            val viewModel =
                TodayViewModel(
                    repository = repo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.onQuickAction(countHabit)
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.errorMessage)
            viewModel.dismissError()
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.errorMessage)

            viewModel.onQuickAction(measureHabit)
            advanceUntilIdle()
            viewModel.commitEntry(measureHabit, today, Fixed.ONE, null)
            advanceUntilIdle()
            val target = assertNotNull(viewModel.uiState.value.commitDialogTarget)
            assertNotNull(target.errorMessage)
        }

    @Test
    fun staleDialogRequestsDoNotCloseNewlyOpenedDialogs() =
        runTest(UnconfinedTestDispatcher()) {
            val habitA = Habit(name = "Habit A", type = HabitType.MEASURABLE, targetValue = Fixed.of(10), sortOrder = 0)
            val habitB = Habit(name = "Habit B", type = HabitType.MEASURABLE, targetValue = Fixed.of(10), sortOrder = 1)
            val delegate = InMemoryHabitRepository(initialHabits = listOf(habitA, habitB))
            val saveGate = CompletableDeferred<Unit>()
            val recordGate = CompletableDeferred<Unit>()
            val suspendingRepo = GatedHabitRepository(delegate, saveGate, recordGate)
            val viewModel =
                TodayViewModel(
                    repository = suspendingRepo,
                    todayProvider = { today },
                    clock = fixedClock,
                    scope = backgroundScope,
                )
            advanceUntilIdle()

            viewModel.onQuickAction(habitA)
            viewModel.commitEntry(habitA, today, Fixed.of(5), null)
            viewModel.dismissCommitDialog()
            viewModel.onQuickAction(habitB)

            recordGate.complete(Unit)
            advanceUntilIdle()
            assertEquals(
                habitB.id,
                viewModel.uiState.value.commitDialogTarget
                    ?.habit
                    ?.id,
            )

            viewModel.openCreateDialog()
            viewModel.createHabit(Habit(name = "Habit C", type = HabitType.BOOLEAN))
            viewModel.dismissCreateDialog()
            viewModel.openCreateDialog()

            saveGate.complete(Unit)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isCreateDialogOpen)
        }
}

private class GatedHabitRepository(
    private val delegate: HabitRepository,
    private val saveGate: CompletableDeferred<Unit>,
    private val recordGate: CompletableDeferred<Unit>,
) : HabitRepository by delegate {
    override suspend fun saveHabit(habit: Habit) {
        saveGate.await()
        delegate.saveHabit(habit)
    }

    override suspend fun recordCompletion(
        habitId: Uuid,
        date: LocalDate,
        value: Fixed,
        note: String?,
        at: Instant,
    ): HabitCompletion {
        recordGate.await()
        return delegate.recordCompletion(habitId, date, value, note, at)
    }
}
