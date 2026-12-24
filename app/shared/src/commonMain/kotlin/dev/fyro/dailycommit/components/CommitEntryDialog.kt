package dev.fyro.dailycommit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate

@Composable
fun CommitEntryDialog(
    habit: Habit,
    date: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (value: Fixed, note: String?) -> Unit,
    currentTotal: Fixed = Fixed.ZERO,
    onUndoLatest: (() -> Unit)? = null,
    errorMessage: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val defaultAmount =
        when (habit.type) {
            HabitType.BOOLEAN, HabitType.COUNT -> "1"
            HabitType.MEASURABLE -> ""
        }
    var amountText by remember(habit.id, date) { mutableStateOf(defaultAmount) }
    var noteText by remember(habit.id, date) { mutableStateOf("") }
    var showErrors by remember(habit.id, date) { mutableStateOf(false) }

    val parsedAmount = Fixed.parseOrNull(amountText)
    val isAmountValid =
        habit.type == HabitType.BOOLEAN ||
            (parsedAmount != null && parsedAmount > Fixed.ZERO)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commit: ${habit.name}") },
        text = {
            CommitEntryDialogContent(
                habit = habit,
                date = date,
                currentTotal = currentTotal,
                amountText = amountText,
                onAmountChange = { amountText = it },
                showAmountError = showErrors && !isAmountValid,
                noteText = noteText,
                onNoteChange = { noteText = it },
                onUndoLatest = onUndoLatest,
                errorMessage = errorMessage,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!isAmountValid) {
                        showErrors = true
                        return@TextButton
                    }
                    val finalValue = if (habit.type == HabitType.BOOLEAN) Fixed.ONE else parsedAmount!!
                    val normalizedNote = noteText.trim().ifBlank { null }
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onConfirm(finalValue, normalizedNote)
                },
            ) {
                Text("Commit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun CommitEntryDialogContent(
    habit: Habit,
    date: LocalDate,
    currentTotal: Fixed,
    amountText: String,
    onAmountChange: (String) -> Unit,
    showAmountError: Boolean,
    noteText: String,
    onNoteChange: (String) -> Unit,
    onUndoLatest: (() -> Unit)?,
    errorMessage: String?,
) {
    val amountLabel = habit.unit?.let { "Amount ($it)" } ?: "Amount"
    val progressSummary = remember(habit, currentTotal) { formatLoggedProgress(habit, currentTotal) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Date: $date",
            style = DailyCommitTheme.typography.date,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (progressSummary != null) {
            Text(
                text = progressSummary,
                style = DailyCommitTheme.typography.progress,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (habit.type != HabitType.BOOLEAN) {
            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChange,
                label = { Text(amountLabel) },
                placeholder = { Text("e.g. 25") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = showAmountError,
                supportingText =
                    if (showAmountError) {
                        { Text("Enter a number greater than 0 (max 2 decimals)") }
                    } else {
                        null
                    },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = noteText,
            onValueChange = onNoteChange,
            label = { Text("Note (optional)") },
            placeholder = { Text("Short commit message...") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (onUndoLatest != null && currentTotal > Fixed.ZERO) {
            TextButton(onClick = onUndoLatest) {
                Text("Undo latest entry")
            }
        }
    }
}

private fun formatLoggedProgress(
    habit: Habit,
    currentTotal: Fixed,
): String? {
    if (currentTotal <= Fixed.ZERO) return null
    val unitSuffix = habit.unit?.let { " $it" }.orEmpty()
    return when {
        habit.type == HabitType.BOOLEAN -> "Logged for this day"
        habit.targetValue > Fixed.ZERO -> "Logged: $currentTotal / ${habit.targetValue}$unitSuffix"
        else -> "Logged: $currentTotal$unitSuffix"
    }
}
