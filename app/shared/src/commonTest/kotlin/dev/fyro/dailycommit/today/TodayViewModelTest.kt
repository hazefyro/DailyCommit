package dev.fyro.dailycommit.today

import dev.fyro.dailycommit.components.formatStreakLength
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitStreak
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
    fun switchesLayoutsAndIgnoresFutureDatesForCommitDialog() =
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

            viewModel.openCommitDialog(habit, date = LocalDate(2026, 12, 22))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.commitDialogTarget)

            val yesterday = LocalDate(2026, 12, 20)
            viewModel.openCommitDialog(habit, date = yesterday)
            advanceUntilIdle()
            val dialogTarget = assertNotNull(viewModel.uiState.value.commitDialogTarget)
            assertEquals(yesterday, dialogTarget.date)

            viewModel.dismissCommitDialog()
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.commitDialogTarget)
        }

    @Test
    fun formatsTodayDatesWeekAndCompactLabels() {
        val sunday = LocalDate(2026, 12, 20)
        assertEquals("Sunday, December 20", formatTodayDate(sunday))

        val week = weekDatesFor(sunday)
        assertEquals(7, week.size)
        assertEquals(LocalDate(2026, 12, 14), week.first())
        assertEquals(sunday, week.last())

        val boolHabit = Habit(name = "Commit", type = HabitType.BOOLEAN)
        assertEquals(
            "12 day streak",
            formatHabitCompactSubtitle(boolHabit, Fixed.ONE, true, HabitStreak(current = 12, longest = 21)),
        )
        assertEquals(
            "Not done yet",
            formatHabitCompactSubtitle(boolHabit, Fixed.ZERO, false, HabitStreak(current = 0, longest = 0)),
        )

        assertEquals(
            "3 week streak",
            formatHabitCompactSubtitle(boolHabit, Fixed.ZERO, false, HabitStreak(3, 5, StreakUnit.WEEKS)),
        )
        assertEquals("Completed today", formatHabitCompactSubtitle(boolHabit, Fixed.ONE, true, streak = null))
        assertEquals("Not done yet", formatHabitCompactSubtitle(boolHabit, Fixed.ZERO, false, streak = null))
        assertEquals("12d", formatStreakLength(12, StreakUnit.DAYS))
        assertEquals("3w", formatStreakLength(3, StreakUnit.WEEKS))

        val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")
        assertEquals(
            "5 / 8 glasses",
            formatHabitCompactSubtitle(water, Fixed.of(5), false, HabitStreak(0, 0)),
        )
        assertNull(formatQuickActionLabel(water, isCompletedToday = false, wide = false))
        assertEquals("1 glasses", formatQuickActionLabel(water, isCompletedToday = false, wide = true))

        val read = Habit(name = "Read", type = HabitType.MEASURABLE, targetValue = Fixed.of(100), unit = "pages")
        assertEquals("Log", formatQuickActionLabel(read, isCompletedToday = false, wide = false))
        assertEquals("Log pages", formatQuickActionLabel(read, isCompletedToday = false, wide = true))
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
                    targetValue = Fixed.of(100),
                    sortOrder = 0,
                )
            val maxCompletion =
                HabitCompletion(
                    habitId = countHabit.id,
                    value = Fixed(Long.MAX_VALUE),
                    date = today,
                )
            val repo =
                InMemoryHabitRepository(
                    initialHabits = listOf(countHabit),
                    initialCompletions = listOf(maxCompletion),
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

            viewModel.openCommitDialog(countHabit, today)
            advanceUntilIdle()
            viewModel.commitEntry(countHabit, today, Fixed.ONE, null)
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

            viewModel.openCommitDialog(habitA, today)
            viewModel.commitEntry(habitA, today, Fixed.of(5), null)
            viewModel.dismissCommitDialog()
            viewModel.openCommitDialog(habitB, today)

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
