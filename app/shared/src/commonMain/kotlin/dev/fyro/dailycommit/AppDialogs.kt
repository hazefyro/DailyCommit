package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import dev.fyro.dailycommit.components.CommitEntryDialog
import dev.fyro.dailycommit.entry.DayEntrySheet
import dev.fyro.dailycommit.entry.DayEntryUiState
import dev.fyro.dailycommit.entry.DayEntryViewModel
import dev.fyro.dailycommit.today.TodayUiState
import dev.fyro.dailycommit.today.TodayViewModel
import kotlinx.datetime.LocalDate

@Composable
internal fun OpenDayEntry(
    state: State<DayEntryUiState?>,
    today: LocalDate,
    viewModel: DayEntryViewModel,
) {
    val entry = state.value ?: return
    DayEntrySheet(entry = entry, today = today, onDismiss = viewModel::dismiss, onSave = viewModel::save)
}

@Composable
internal fun OpenCommitDialog(
    state: State<TodayUiState>,
    viewModel: TodayViewModel,
) {
    val target = state.value.commitDialogTarget ?: return
    CommitEntryDialog(
        habit = target.habit,
        date = target.date,
        currentTotal = target.currentTotal,
        errorMessage = target.errorMessage,
        onDismiss = viewModel::dismissCommitDialog,
        onConfirm = { value, note -> viewModel.commitEntry(target.habit, target.date, value, note) },
        onUndoLatest = { viewModel.undoLatestEntry(target.habit, target.date) },
    )
}
