package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.today.currentSystemDate

/** What the Data section of settings can do. */
class DataActions(
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onConfirmImport: () -> Unit,
    val onCancelImport: () -> Unit,
    val onDismissMessage: () -> Unit,
)

internal fun dataActionsOf(
    filePicker: BackupFilePicker,
    viewModel: BackupViewModel,
) = DataActions(
    onExport = { filePicker.createFile("dailycommit-${currentSystemDate()}.json") },
    onImport = filePicker.openFile,
    onConfirmImport = viewModel::confirmImport,
    onCancelImport = viewModel::cancelImport,
    onDismissMessage = viewModel::dismissMessage,
)
