package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.backup.BackupContent
import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.ImportSummary
import dev.fyro.dailycommit.backup.changesFrom
import dev.fyro.dailycommit.backup.readBackup
import dev.fyro.dailycommit.backup.summaryOf
import dev.fyro.dailycommit.backup.toBackupText
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

enum class BackupMessage(
    val text: String,
) {
    EXPORTED("Data exported."),
    EXPORT_FAILED("The file could not be saved. Try another folder."),
    IMPORTED("Data imported."),
    UP_TO_DATE("Nothing to import. Your data is already up to date."),
    READ_FAILED("The file could not be opened. Nothing was changed."),
    DAMAGED("This file is damaged or is not a DailyCommit export. Nothing was changed."),
    NEWER_FORMAT("This file needs a newer version of DailyCommit. Update the app first. Nothing was changed."),
}

@Immutable
data class ImportPreview(
    val data: HabitData,
    val summary: ImportSummary,
)

@Immutable
data class BackupUiState(
    /** The import that waits for the user's confirmation. */
    val preview: ImportPreview? = null,
    val message: BackupMessage? = null,
)

/** Exports all data to a file and imports it back. */
class BackupViewModel(
    private val repository: HabitRepository,
    private val clock: Clock = Clock.System,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun export(file: BackupFile) {
        dismissMessage()
        actionScope.launch {
            val text = withContext(Dispatchers.Default) { repository.exportData().toBackupText(clock.now()) }
            show(if (file.write(text)) BackupMessage.EXPORTED else BackupMessage.EXPORT_FAILED)
        }
    }

    /** Checks [file] and asks for a confirmation when it would change something. */
    fun prepareImport(file: BackupFile) {
        dismissMessage()
        actionScope.launch {
            val text = file.read() ?: return@launch show(BackupMessage.READ_FAILED)
            when (val content = withContext(Dispatchers.Default) { readBackup(text) }) {
                BackupContent.Damaged -> show(BackupMessage.DAMAGED)
                BackupContent.NewerFormat -> show(BackupMessage.NEWER_FORMAT)
                is BackupContent.Valid -> showDamagedOnFailure { preview(content.data) }
            }
        }
    }

    fun confirmImport() {
        val data = _uiState.value.preview?.data ?: return
        cancelImport()
        actionScope.launch {
            showDamagedOnFailure {
                repository.importData(data)
                show(BackupMessage.IMPORTED)
            }
        }
    }

    fun cancelImport() {
        _uiState.update { it.copy(preview = null) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private suspend fun preview(data: HabitData) {
        val current = repository.exportData()
        val summary = withContext(Dispatchers.Default) { current.summaryOf(current.changesFrom(data)) }
        if (summary.isEmpty) {
            // Saves records that the user deleted elsewhere. There is nothing visible to confirm.
            repository.importData(data)
            show(BackupMessage.UP_TO_DATE)
        } else {
            _uiState.update { it.copy(preview = ImportPreview(data, summary)) }
        }
    }

    private suspend fun showDamagedOnFailure(action: suspend () -> Unit) {
        try {
            action()
        } catch (_: IllegalArgumentException) {
            // A timestamp that the database cannot store.
            show(BackupMessage.DAMAGED)
        } catch (_: ArithmeticException) {
            // A total of a day that is too large.
            show(BackupMessage.DAMAGED)
        }
    }

    private fun show(message: BackupMessage) {
        _uiState.update { it.copy(message = message) }
    }
}

/** For example "Adds 2 habits and 1 entry. Updates 3 entries." */
internal fun ImportSummary.describe(): String =
    listOfNotNull(
        describeRecords(addedHabits, addedEntries)?.let { "Adds $it." },
        describeRecords(changedHabits, changedEntries)?.let { "Updates $it." },
    ).joinToString(" ")

private fun describeRecords(
    habits: Int,
    entries: Int,
): String? =
    listOfNotNull(
        habits.takeIf { it > 0 }?.let { if (it == 1) "1 habit" else "$it habits" },
        entries.takeIf { it > 0 }?.let { if (it == 1) "1 entry" else "$it entries" },
    ).joinToString(" and ").ifEmpty { null }
