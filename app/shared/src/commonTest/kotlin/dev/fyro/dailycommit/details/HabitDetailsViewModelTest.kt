package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.ManualDispatcher
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.asTimeZone
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HabitDetailsViewModelTest {
    // Monday, December 21, 2026
    private var today = LocalDate(2026, 12, 21)
    private var timeZone: TimeZone = TimeZone.UTC
    private val water =
        Habit(
            name = "Water",
            type = HabitType.COUNT,
            targetValue = Fixed.of(8),
            unit = "glasses",
            createdAt = Instant.parse("2026-12-10T12:00:00Z"),
        )

    @Test
    fun opensCurrentMonthAndCloses() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(water)), backgroundScope)
            assertNull(viewModel.uiState.value)

            viewModel.open(water.id)
            val state = assertNotNull(viewModel.uiState.value)
            assertEquals(water, state.habit)
            assertEquals(YearMonth(2026, 12), state.month)
            assertEquals(31, state.days.size)
            assertFalse(state.canShowNextMonth)

            viewModel.close()
            assertNull(viewModel.uiState.value)
        }

    @Test
    fun changesMonthsButNotIntoTheFuture() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(water)), backgroundScope)
            viewModel.open(water.id)

            viewModel.showNextMonth()
            assertEquals(YearMonth(2026, 12), viewModel.uiState.value?.month)

            repeat(12) { viewModel.showPreviousMonth() }
            assertEquals(YearMonth(2025, 12), viewModel.uiState.value?.month)
            assertEquals(true, viewModel.uiState.value?.canShowNextMonth)

            repeat(13) { viewModel.showNextMonth() }
            assertEquals(YearMonth(2026, 12), viewModel.uiState.value?.month)
            assertEquals(false, viewModel.uiState.value?.canShowNextMonth)
        }

    @Test
    fun startsAtCurrentMonthWhenReopened() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(water)), backgroundScope)
            viewModel.open(water.id)
            viewModel.showPreviousMonth()
            viewModel.close()

            viewModel.open(water.id)

            assertEquals(YearMonth(2026, 12), viewModel.uiState.value?.month)
        }

    @Test
    fun newMonthMovesTheCurrentMonthButKeepsAnEarlierOne() =
        runTest(UnconfinedTestDispatcher()) {
            today = LocalDate(2026, 12, 31)
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(water)), backgroundScope)
            viewModel.open(water.id)

            today = LocalDate(2027, 1, 1)
            viewModel.refreshDate()
            assertEquals(YearMonth(2027, 1), viewModel.uiState.value?.month)

            viewModel.showPreviousMonth()
            today = LocalDate(2027, 2, 1)
            viewModel.refreshDate()
            assertEquals(YearMonth(2026, 12), viewModel.uiState.value?.month)
        }

    @Test
    fun closesWhenHabitDisappearsAndStaysClosedAfterRestore() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = InMemoryHabitRepository(initialHabits = listOf(water))
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(water.id)

            repository.archiveHabit(water.id)
            assertNull(viewModel.uiState.value)
            repository.unarchiveHabit(water.id)
            assertNull(viewModel.uiState.value)

            viewModel.open(water.id)
            viewModel.showPreviousMonth()
            repository.deleteHabit(water.id)
            assertNull(viewModel.uiState.value)
            viewModel.showPreviousMonth()
            assertNull(viewModel.uiState.value)
        }

    @Test
    fun updatesProgressAndCalendarAfterAnEntry() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = InMemoryHabitRepository(initialHabits = listOf(water))
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(water.id)

            repository.recordCompletion(water.id, today, Fixed.of(5))
            val partial = assertNotNull(viewModel.uiState.value)
            assertEquals(Fixed.of(5), partial.todayTotal)
            assertFalse(partial.isCompletedToday)
            assertEquals(DayStatus.PARTIAL, partial.statusOn(21))

            repository.recordCompletion(water.id, today, Fixed.of(3))
            val complete = assertNotNull(viewModel.uiState.value)
            assertTrue(complete.isCompletedToday)
            assertEquals(DayStatus.COMPLETE, complete.statusOn(21))
            assertEquals(HabitStreak(current = 1, longest = 1), complete.streak)
        }

    @Test
    fun todayAndDaysBeforeTheHabitStartedAreNotMissed() =
        runTest(UnconfinedTestDispatcher()) {
            val repository =
                InMemoryHabitRepository(
                    initialHabits = listOf(water),
                    initialCompletions = listOf(entry(water, LocalDate(2026, 12, 7), Fixed.of(8))),
                )
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(water.id)

            val state = assertNotNull(viewModel.uiState.value)
            assertEquals(DayStatus.REST, state.statusOn(6))
            assertEquals(DayStatus.COMPLETE, state.statusOn(7))
            assertEquals(DayStatus.MISSED, state.statusOn(20))
            assertEquals(DayStatus.REST, state.statusOn(21))
        }

    @Test
    fun newTimeZoneOnTheSameDayUpdatesTheCalendar() =
        runTest(UnconfinedTestDispatcher()) {
            val late = water.copy(createdAt = Instant.parse("2026-12-10T23:30:00Z"))
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(late)), backgroundScope)
            viewModel.open(late.id)
            assertEquals(DayStatus.MISSED, viewModel.uiState.value?.statusOn(10))

            timeZone = UtcOffset(hours = 1).asTimeZone()
            viewModel.refreshDate()

            assertEquals(DayStatus.REST, viewModel.uiState.value?.statusOn(10))
            assertEquals(DayStatus.MISSED, viewModel.uiState.value?.statusOn(11))
        }

    @Test
    fun weeklyHabitCountsWeeksWithoutMissedDays() =
        runTest(UnconfinedTestDispatcher()) {
            val run =
                Habit(
                    name = "Run",
                    frequency = HabitFrequency.Weekly(times = 2),
                    createdAt = Instant.parse("2026-12-01T12:00:00Z"),
                )
            val repository =
                InMemoryHabitRepository(
                    initialHabits = listOf(run),
                    initialCompletions = listOf(15, 17, 21).map { entry(run, LocalDate(2026, 12, it)) },
                )
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(run.id)

            val state = assertNotNull(viewModel.uiState.value)
            assertEquals(HabitStreak(current = 1, longest = 1, unit = StreakUnit.WEEKS), state.streak)
            assertEquals(1, state.completedThisWeek)
            assertTrue(state.days.none { it.status == DayStatus.MISSED })
        }

    @Test
    fun habitWithoutGoalCountsTheCurrentMonthEvenWhenAnotherIsShown() =
        runTest(UnconfinedTestDispatcher()) {
            val journal = Habit(name = "Journal", frequency = HabitFrequency.None)
            val dates = listOf(LocalDate(2026, 11, 3), LocalDate(2026, 12, 2), LocalDate(2026, 12, 9))
            val repository =
                InMemoryHabitRepository(
                    initialHabits = listOf(journal),
                    initialCompletions = dates.map { entry(journal, it) },
                )
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(journal.id)
            viewModel.showPreviousMonth()

            val state = assertNotNull(viewModel.uiState.value)
            assertNull(state.streak)
            assertEquals(2, state.completedThisMonth)
            assertEquals(DayStatus.COMPLETE, state.statusOn(3))
        }

    @Test
    fun statisticsFollowThePeriodAndEveryEntry() =
        runTest(UnconfinedTestDispatcher()) {
            val repository =
                InMemoryHabitRepository(
                    initialHabits = listOf(water),
                    initialCompletions = listOf(entry(water, LocalDate(2026, 11, 1), Fixed.of(8))),
                )
            val viewModel = viewModel(repository, backgroundScope)
            viewModel.open(water.id)
            assertEquals(
                StatisticsPeriod.LAST_YEAR,
                viewModel.uiState.value
                    ?.statistics
                    ?.period,
            )
            assertEquals(
                1,
                viewModel.uiState.value
                    ?.statistics
                    ?.met,
            )

            viewModel.selectPeriod(StatisticsPeriod.LAST_30_DAYS)
            viewModel.showPreviousMonth()
            assertEquals(
                0,
                viewModel.uiState.value
                    ?.statistics
                    ?.met,
            )

            repository.recordCompletion(water.id, today, Fixed.of(8))
            val statistics = assertNotNull(viewModel.uiState.value?.statistics)
            assertEquals(StatisticsPeriod.LAST_30_DAYS, statistics.period)
            assertEquals(1 to 30, statistics.met to statistics.counted)

            viewModel.close()
            viewModel.selectPeriod(StatisticsPeriod.ALL)
            viewModel.open(water.id)
            assertEquals(
                StatisticsPeriod.LAST_YEAR,
                viewModel.uiState.value
                    ?.statistics
                    ?.period,
            )
        }

    @Test
    fun aHabitWithoutEntriesHasNoStatistics() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(InMemoryHabitRepository(initialHabits = listOf(water)), backgroundScope)
            viewModel.open(water.id)

            assertNull(assertNotNull(viewModel.uiState.value).statistics)
        }

    @Test
    fun historyIsCalculatedOnlyInTheCalculationContext() =
        runTest(UnconfinedTestDispatcher()) {
            val calculations = ManualDispatcher()
            val viewModel =
                HabitDetailsViewModel(
                    repository = InMemoryHabitRepository(initialHabits = listOf(water)),
                    todayProvider = { today },
                    scope = backgroundScope,
                    calculationContext = calculations,
                )
            viewModel.open(water.id)
            assertNull(viewModel.uiState.value)

            calculations.runAll()
            assertEquals(water, viewModel.uiState.value?.habit)
        }

    private fun viewModel(
        repository: InMemoryHabitRepository,
        scope: CoroutineScope,
    ) = HabitDetailsViewModel(
        repository = repository,
        todayProvider = { today },
        timeZoneProvider = { timeZone },
        scope = scope,
        calculationContext = EmptyCoroutineContext,
    )

    private fun entry(
        habit: Habit,
        date: LocalDate,
        value: Fixed = Fixed.ONE,
    ) = HabitCompletion(habitId = habit.id, date = date, value = value)

    private fun HabitDetailsUiState.statusOn(day: Int): DayStatus = days[day - 1].status
}
