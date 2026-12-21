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
) {
    val defaultAmount =
        when (habit.type) {
            HabitType.BOOLEAN, HabitType.COUNT -> "1"
            HabitType.MEASURABLE -> ""
        }
    var amountText by remember(habit.id) { mutableStateOf(defaultAmount) }
    var noteText by remember(habit.id) { mutableStateOf("") }
    var showErrors by remember(habit.id) { mutableStateOf(false) }

    val parsedAmount = Fixed.parseOrNull(amountText)
    val isAmountValid =
        habit.type == HabitType.BOOLEAN ||
            (parsedAmount != null && parsedAmount > Fixed.ZERO)
    val amountLabel = habit.unit?.let { "Amount ($it)" } ?: "Amount"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commit: ${habit.name}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Date: $date",
                    style = DailyCommitTheme.typography.date,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (habit.type != HabitType.BOOLEAN) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(amountLabel) },
                        placeholder = { Text("e.g. 25") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = showErrors && !isAmountValid,
                        supportingText =
                            if (showErrors && !isAmountValid) {
                                { Text("Enter a number greater than 0 (max 2 decimals)") }
                            } else {
                                null
                            },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Short commit message...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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
