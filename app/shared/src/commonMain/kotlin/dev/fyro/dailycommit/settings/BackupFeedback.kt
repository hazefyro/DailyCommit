package dev.fyro.dailycommit.settings

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.fyro.dailycommit.components.ConfirmationDialog
import dev.fyro.dailycommit.components.DailyCommitIcons

/** Confirms an import and tells how an export or import went. */
@Composable
internal fun BackupFeedback(
    state: BackupUiState,
    actions: DataActions,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.text, duration = SnackbarDuration.Long)
        actions.onDismissMessage()
    }

    if (state.preview != null) {
        ConfirmationDialog(
            icon = DailyCommitIcons.Download,
            title = "Import data?",
            message = "${state.preview.summary.describe()} Everything else stays as it is.",
            confirmLabel = "Import",
            onConfirm = actions.onConfirmImport,
            onDismiss = actions.onCancelImport,
        )
    }
}
