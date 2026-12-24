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
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_cancel
import dev.fyro.dailycommit.resources.commit_action
import dev.fyro.dailycommit.resources.commit_amount
import dev.fyro.dailycommit.resources.commit_amount_error
import dev.fyro.dailycommit.resources.commit_amount_example
import dev.fyro.dailycommit.resources.commit_amount_with_unit
import dev.fyro.dailycommit.resources.commit_date
import dev.fyro.dailycommit.resources.commit_logged
import dev.fyro.dailycommit.resources.commit_logged_amount
import dev.fyro.dailycommit.resources.commit_note
import dev.fyro.dailycommit.resources.commit_note_example
import dev.fyro.dailycommit.resources.commit_title
import dev.fyro.dailycommit.resources.commit_undo
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.today.TodayError
import dev.fyro.dailycommit.today.message
import dev.fyro.dailycommit.today.ofTarget
import dev.fyro.dailycommit.today.withUnit
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
fun CommitEntryDialog(
    habit: Habit,
    date: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (value: Fixed, note: String?) -> Unit,
    currentTotal: Fixed = Fixed.ZERO,
    onUndoLatest: (() -> Unit)? = null,
    error: TodayError? = null,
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
        title = { Text(stringResource(Res.string.commit_title, habit.name)) },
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
                error = error,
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
                Text(stringResource(Res.string.commit_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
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
    error: TodayError?,
) {
    val amountLabel =
        habit.unit?.let { stringResource(Res.string.commit_amount_with_unit, it) }
            ?: stringResource(Res.string.commit_amount)
    val progressSummary = remember(habit, currentTotal) { formatLoggedProgress(habit, currentTotal) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.commit_date, date),
            style = DailyCommitTheme.typography.date,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (progressSummary != null) {
            Text(
                text = progressSummary.asString(),
                style = DailyCommitTheme.typography.progress,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (habit.type != HabitType.BOOLEAN) {
            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChange,
                label = { Text(amountLabel) },
                placeholder = { Text(stringResource(Res.string.commit_amount_example)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = showAmountError,
                supportingText =
                    if (showAmountError) {
                        { Text(stringResource(Res.string.commit_amount_error)) }
                    } else {
                        null
                    },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = noteText,
            onValueChange = onNoteChange,
            label = { Text(stringResource(Res.string.commit_note)) },
            placeholder = { Text(stringResource(Res.string.commit_note_example)) },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        if (error != null) {
            Text(
                text = stringResource(error.message),
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (onUndoLatest != null && currentTotal > Fixed.ZERO) {
            TextButton(onClick = onUndoLatest) {
                Text(stringResource(Res.string.commit_undo))
            }
        }
    }
}

private fun formatLoggedProgress(
    habit: Habit,
    currentTotal: Fixed,
): UiText? =
    when {
        currentTotal <= Fixed.ZERO -> null
        habit.type == HabitType.BOOLEAN -> uiText(Res.string.commit_logged)
        habit.targetValue > Fixed.ZERO -> uiText(Res.string.commit_logged_amount, habit.ofTarget(currentTotal))
        else -> uiText(Res.string.commit_logged_amount, habit.withUnit(currentTotal))
    }
