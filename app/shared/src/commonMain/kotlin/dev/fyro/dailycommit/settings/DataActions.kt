package dev.fyro.dailycommit.settings

/** What the Data section of settings can do. */
class DataActions(
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onConfirmImport: () -> Unit,
    val onCancelImport: () -> Unit,
    val onDismissMessage: () -> Unit,
)
