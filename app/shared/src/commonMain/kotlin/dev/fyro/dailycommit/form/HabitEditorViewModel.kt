package dev.fyro.dailycommit.form

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Immutable
data class HabitEditorUiState(
    val editedHabitId: Uuid? = null,
    /** The habit that was just archived, while the user can still undo it. */
    val archivedHabitId: Uuid? = null,
)

/** Changes, archives and deletes existing habits. */
class HabitEditorViewModel(
    private val repository: HabitRepository,
    private val clock: Clock = Clock.System,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val _uiState = MutableStateFlow(HabitEditorUiState())
    val uiState: StateFlow<HabitEditorUiState> = _uiState.asStateFlow()

    fun edit(habitId: Uuid) {
        _uiState.value = HabitEditorUiState(editedHabitId = habitId)
    }

    fun cancel() {
        _uiState.update { it.copy(editedHabitId = null) }
    }

    /** Closes what belongs to other habits, but keeps an open form of this one. */
    fun showOnly(habitId: Uuid) {
        dismissArchived()
        if (_uiState.value.editedHabitId != habitId) cancel()
    }

    fun save(draft: HabitDraft) =
        finishEditing { habitId ->
            repository.getHabit(habitId)?.let { habit ->
                repository.saveHabit(draft.applyTo(habit, at = clock.now()))
            }
        }

    fun archive() =
        finishEditing { habitId ->
            repository.archiveHabit(habitId, at = clock.now())
            _uiState.update { it.copy(archivedHabitId = habitId) }
        }

    fun undoArchive() {
        val habitId = _uiState.value.archivedHabitId ?: return
        dismissArchived()
        actionScope.launch { repository.unarchiveHabit(habitId, at = clock.now()) }
    }

    fun dismissArchived() {
        _uiState.update { it.copy(archivedHabitId = null) }
    }

    fun delete() = finishEditing { habitId -> repository.deleteHabit(habitId, at = clock.now()) }

    /** Closes the form only after [action] is stored. */
    private fun finishEditing(action: suspend (habitId: Uuid) -> Unit) {
        val habitId = _uiState.value.editedHabitId ?: return
        actionScope.launch {
            action(habitId)
            _uiState.update { if (it.editedHabitId == habitId) it.copy(editedHabitId = null) else it }
        }
    }
}
