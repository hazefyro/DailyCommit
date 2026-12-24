package dev.fyro.dailycommit.settings

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.fyro.dailycommit.backup.ImportSummary
import dev.fyro.dailycommit.components.ConfirmationDialog
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.backup_damaged
import dev.fyro.dailycommit.resources.backup_export_failed
import dev.fyro.dailycommit.resources.backup_exported
import dev.fyro.dailycommit.resources.backup_imported
import dev.fyro.dailycommit.resources.backup_newer_format
import dev.fyro.dailycommit.resources.backup_read_failed
import dev.fyro.dailycommit.resources.backup_up_to_date
import dev.fyro.dailycommit.resources.import_action
import dev.fyro.dailycommit.resources.import_adds
import dev.fyro.dailycommit.resources.import_entries
import dev.fyro.dailycommit.resources.import_habits
import dev.fyro.dailycommit.resources.import_habits_and_entries
import dev.fyro.dailycommit.resources.import_message
import dev.fyro.dailycommit.resources.import_message_two
import dev.fyro.dailycommit.resources.import_title
import dev.fyro.dailycommit.resources.import_updates
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Confirms an import and tells how an export or import went. */
@Composable
internal fun BackupFeedback(
    state: BackupUiState,
    actions: DataActions,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(getString(message.text), duration = SnackbarDuration.Long)
        actions.onDismissMessage()
    }

    if (state.preview != null) {
        ConfirmationDialog(
            icon = DailyCommitIcons.Download,
            title = stringResource(Res.string.import_title),
            message = describeImport(state.preview.summary).asString(),
            confirmLabel = stringResource(Res.string.import_action),
            onConfirm = actions.onConfirmImport,
            onDismiss = actions.onCancelImport,
        )
    }
}

internal val BackupMessage.text: StringResource
    get() =
        when (this) {
            BackupMessage.EXPORTED -> Res.string.backup_exported
            BackupMessage.EXPORT_FAILED -> Res.string.backup_export_failed
            BackupMessage.IMPORTED -> Res.string.backup_imported
            BackupMessage.UP_TO_DATE -> Res.string.backup_up_to_date
            BackupMessage.READ_FAILED -> Res.string.backup_read_failed
            BackupMessage.DAMAGED -> Res.string.backup_damaged
            BackupMessage.NEWER_FORMAT -> Res.string.backup_newer_format
        }

/** For example "Adds 2 habits and 1 entry. Updates 3 entries. Everything else stays as it is." */
internal fun describeImport(summary: ImportSummary): UiText {
    val changes =
        listOfNotNull(
            describeRecords(summary.addedHabits, summary.addedEntries)?.let { uiText(Res.string.import_adds, it) },
            describeRecords(summary.changedHabits, summary.changedEntries)
                ?.let { uiText(Res.string.import_updates, it) },
        )
    return if (changes.size == 2) {
        uiText(Res.string.import_message_two, changes[0], changes[1])
    } else {
        // An import without any change is never shown.
        uiText(Res.string.import_message, changes.single())
    }
}

private fun describeRecords(
    habits: Int,
    entries: Int,
): UiText? {
    val habitsText = uiTextFor(habits, Res.plurals.import_habits)
    val entriesText = uiTextFor(entries, Res.plurals.import_entries)
    return when {
        habits > 0 && entries > 0 -> uiText(Res.string.import_habits_and_entries, habitsText, entriesText)
        habits > 0 -> habitsText
        entries > 0 -> entriesText
        else -> null
    }
}
