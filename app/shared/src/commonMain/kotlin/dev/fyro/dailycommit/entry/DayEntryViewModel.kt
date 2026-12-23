package dev.fyro.dailycommit.entry

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.today.currentSystemDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** What was saved for a day when it was opened. */
@Immutable
data class DayEntryUiState(
    val habit: Habit,
    val date: LocalDate,
    val total: Fixed,
    /** All notes of the day, each on its own line. */
    val note: String,
)

/** Changes everything that was logged for one habit on one day. */
class DayEntryViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val clock: Clock = Clock.System,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val _uiState = MutableStateFlow<DayEntryUiState?>(null)

    /** Null while no day is open. */
    val uiState: StateFlow<DayEntryUiState?> = _uiState.asStateFlow()

    /** Does nothing for a future day. */
    fun open(
        habitId: Uuid,
        date: LocalDate,
    ) {
        if (date > todayProvider()) return
        actionScope.launch {
            val habit = repository.getHabit(habitId) ?: return@launch
            val entries = repository.observeCompletions().first().filter { it.habitId == habitId && it.date == date }
            val total = habit.dailyTotals(entries)[date] ?: Fixed.ZERO
            _uiState.value =
                DayEntryUiState(
                    habit = habit,
                    date = date,
                    // Several entries still mean only that the day is done.
                    total = if (habit.type == HabitType.BOOLEAN) minOf(total, Fixed.ONE) else total,
                    note = entries.mapNotNull { it.note }.joinToString("\n"),
                )
        }
    }

    fun dismiss() {
        _uiState.value = null
    }

    /** Closes the day only after the change is stored. */
    fun save(
        total: Fixed,
        note: String,
    ) {
        val entry = _uiState.value ?: return
        if (total == entry.total && note == entry.note) return dismiss()
        actionScope.launch {
            repository.replaceDay(
                habitId = entry.habit.id,
                date = entry.date,
                total = total,
                note = note,
                at = clock.now(),
            )
            _uiState.update { current -> current.takeIf { it != entry } }
        }
    }
}
