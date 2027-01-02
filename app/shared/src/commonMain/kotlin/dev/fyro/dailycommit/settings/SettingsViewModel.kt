package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.lock.AutoLockDelay
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.archivedHabits
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

sealed interface SettingsPage {
    /** The page that opens when the user goes back. Null means Today. */
    val parent: SettingsPage?

    data object Main : SettingsPage {
        override val parent: SettingsPage? = null
    }

    data object Archive : SettingsPage {
        override val parent: SettingsPage = Main
    }

    data object AutoLock : SettingsPage {
        override val parent: SettingsPage = Main
    }

    data object Licenses : SettingsPage {
        override val parent: SettingsPage = Main
    }

    data class LicenseText(
        val license: License,
    ) : SettingsPage {
        override val parent: SettingsPage = Licenses
    }
}

@Immutable
data class ArchivedHabitItem(
    val habit: Habit,
    val archivedOn: LocalDate,
    val isArchivedThisYear: Boolean,
)

@Immutable
data class SettingsUiState(
    /** Null while settings are closed. */
    val page: SettingsPage? = null,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val archivedHabits: List<ArchivedHabitItem> = emptyList(),
    val isAppLockOn: Boolean = false,
    val autoLockDelay: AutoLockDelay = AutoLockDelay.IMMEDIATELY,
)

class SettingsViewModel(
    private val repository: HabitRepository,
    private val store: SettingsStore,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZoneContext.System.currentTimeZone() },
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val page = MutableStateFlow<SettingsPage?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(repository.observeHabits(), store.settings, page) { habits, settings, page ->
            SettingsUiState(
                page = page,
                theme = settings.theme,
                archivedHabits = habits.archivedHabits().map(::toArchivedItem),
                isAppLockOn = settings.isAppLockOn,
                autoLockDelay = settings.autoLockDelay,
            )
        }.stateIn(
            scope = actionScope,
            started = SharingStarted.Eagerly,
            initialValue = SettingsUiState(theme = store.settings.value.theme),
        )

    private fun toArchivedItem(habit: Habit): ArchivedHabitItem {
        val timeZone = timeZoneProvider()
        val archivedOn = (habit.archivedAt ?: habit.updatedAt).toLocalDateTime(timeZone).date
        val today = clock.now().toLocalDateTime(timeZone).date
        return ArchivedHabitItem(
            habit = habit,
            archivedOn = archivedOn,
            isArchivedThisYear = archivedOn.year == today.year,
        )
    }

    fun open(page: SettingsPage = SettingsPage.Main) {
        this.page.value = page
    }

    fun close() {
        page.value = null
    }

    fun back() {
        page.update { it?.parent }
    }

    fun setTheme(theme: ThemeChoice) = store.setTheme(theme)

    fun setAutoLockDelay(delay: AutoLockDelay) = store.setAutoLockDelay(delay)

    fun restore(habitId: Uuid) {
        actionScope.launch { repository.unarchiveHabit(habitId, at = clock.now()) }
    }

    fun delete(habitId: Uuid) {
        actionScope.launch { repository.deleteHabit(habitId, at = clock.now()) }
    }
}
