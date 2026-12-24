package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.updates.UpdateViewModel

/** What the Updates section of settings can do. */
class UpdateActions(
    val onSetAutomatic: (Boolean) -> Unit,
    val onCheckNow: () -> Unit,
    val onDismissMessage: () -> Unit,
)

internal fun updateActionsOf(viewModel: UpdateViewModel) =
    UpdateActions(
        onSetAutomatic = viewModel::setAutomatic,
        onCheckNow = viewModel::checkNow,
        onDismissMessage = viewModel::dismissMessage,
    )
