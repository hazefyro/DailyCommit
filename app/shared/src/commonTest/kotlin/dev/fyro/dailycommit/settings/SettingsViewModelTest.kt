package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.today.TodayLayoutMode
import dev.fyro.dailycommit.today.TodayViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val now = Instant.parse("2026-12-23T12:00:00Z")
    private val created = Instant.parse("2025-01-01T12:00:00Z")
    private val active = Habit(name = "Water", createdAt = created)
    private val spanish =
        Habit(name = "Spanish", createdAt = created, archivedAt = Instant.parse("2026-12-12T12:00:00Z"))
    private val walk = Habit(name = "Walk", createdAt = created, archivedAt = Instant.parse("2025-10-03T12:00:00Z"))
    private val entry = HabitCompletion(habitId = spanish.id, date = LocalDate(2026, 12, 10))
    private val repository =
        InMemoryHabitRepository(
            initialHabits = listOf(active, walk, spanish),
            initialCompletions = listOf(entry),
        )
    private val store = SettingsStore()

    @Test
    fun listsArchivedHabitsLatestFirst() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)

            assertEquals(
                listOf(
                    ArchivedHabitItem(spanish, LocalDate(2026, 12, 12), isArchivedThisYear = true),
                    ArchivedHabitItem(walk, LocalDate(2025, 10, 3), isArchivedThisYear = false),
                ),
                viewModel.uiState.value.archivedHabits,
            )
        }

    @Test
    fun restoredHabitReturnsToTodayWithItsEntries() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)
            val today =
                TodayViewModel(
                    repository = repository,
                    scope = backgroundScope,
                    calculationContext = EmptyCoroutineContext,
                )

            viewModel.restore(spanish.id)

            assertEquals(
                listOf("Walk"),
                viewModel.uiState.value.archivedHabits
                    .map { it.habit.name },
            )
            val restored =
                today.uiState.value.habits
                    .single { it.habit.id == spanish.id }
            assertEquals(mapOf(entry.date to entry.value), restored.totals)
        }

    @Test
    fun deleteRemovesTheHabit() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)

            viewModel.delete(spanish.id)

            assertNull(repository.getHabit(spanish.id))
            assertEquals(listOf(active, walk), repository.observeHabits().first())
            assertEquals(1, viewModel.uiState.value.archivedHabits.size)
        }

    @Test
    fun backClosesOnePageAtATime() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)
            assertNull(viewModel.uiState.value.page)

            viewModel.open(SettingsPage.LicenseText(License.GEIST))
            val visited =
                List(3) {
                    viewModel.back()
                    viewModel.uiState.value.page
                }

            assertEquals(listOf(SettingsPage.Licenses, SettingsPage.Main, null), visited)
        }

    @Test
    fun closeLeavesAnyPage() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)

            viewModel.open(SettingsPage.LicenseText(License.GEIST))
            viewModel.close()

            assertNull(viewModel.uiState.value.page)
        }

    @Test
    fun themeAndLayoutAreStored() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(backgroundScope)
            val today =
                TodayViewModel(
                    repository = repository,
                    settingsStore = store,
                    scope = backgroundScope,
                    calculationContext = EmptyCoroutineContext,
                )

            viewModel.setTheme(ThemeChoice.WHITE)
            today.selectLayoutMode(TodayLayoutMode.WEEK)

            assertEquals(ThemeChoice.WHITE, viewModel.uiState.value.theme)
            assertEquals(TodayLayoutMode.WEEK, today.uiState.value.layoutMode)
            assertEquals(AppSettings(ThemeChoice.WHITE, TodayLayoutMode.WEEK), store.settings.value)
        }

    private fun viewModel(scope: CoroutineScope) =
        SettingsViewModel(
            repository = repository,
            store = store,
            clock =
                object : Clock {
                    override fun now(): Instant = this@SettingsViewModelTest.now
                },
            timeZoneProvider = { TimeZone.UTC },
            scope = scope,
        )
}
