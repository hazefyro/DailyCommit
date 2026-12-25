package dev.fyro.dailycommit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.entry.EntryAmountField
import dev.fyro.dailycommit.entry.EntryCard
import dev.fyro.dailycommit.entry.EntryNoteField
import dev.fyro.dailycommit.form.staysAboveKeyboard
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_cancel
import dev.fyro.dailycommit.resources.commit_amount
import dev.fyro.dailycommit.resources.commit_amount_error
import dev.fyro.dailycommit.resources.commit_amount_with_unit
import dev.fyro.dailycommit.resources.commit_decrease
import dev.fyro.dailycommit.resources.commit_increase
import dev.fyro.dailycommit.resources.commit_logged
import dev.fyro.dailycommit.resources.commit_logged_amount
import dev.fyro.dailycommit.resources.commit_undo
import dev.fyro.dailycommit.resources.quick_action_log
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.formatFullDate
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
    val accent = habit.color.toAccentColor(DailyCommitTheme.isDark)
    key(habit.id, date) {
        val amount = rememberTextFieldState(if (habit.type == HabitType.MEASURABLE) "" else "1")
        val note = rememberTextFieldState()
        val focus = remember { FocusRequester() }
        var showErrors by rememberSaveable { mutableStateOf(false) }
        val value = Fixed.parseOrNull(amount.text.toString())?.takeIf { it > Fixed.ZERO }
        val amountError = if (showErrors && value == null) stringResource(Res.string.commit_amount_error) else null

        AppDialog(onDismiss = onDismiss) {
            CommitHeader(habit, date, currentTotal, accent)
            if (habit.type != HabitType.BOOLEAN) {
                EntryCard(
                    label = stringResource(Res.string.commit_amount),
                    modifier = Modifier.staysAboveKeyboard(errorText = amountError),
                ) {
                    EntryAmountField(
                        label =
                            habit.unit?.let { stringResource(Res.string.commit_amount_with_unit, it) }
                                ?: stringResource(Res.string.commit_amount),
                        amount = amount,
                        unit = habit.unit,
                        errorText = amountError,
                        focus = focus,
                        decreaseLabel = stringResource(Res.string.commit_decrease),
                        increaseLabel = stringResource(Res.string.commit_increase),
                    )
                }
            }
            EntryNoteField(note)
            if (error != null) {
                Text(
                    text = stringResource(error.message),
                    style = DailyCommitTheme.typography.label,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            CommitActions(
                accent = accent,
                onDismiss = onDismiss,
                onUndo = onUndoLatest.takeIf { currentTotal > Fixed.ZERO },
                onConfirm = {
                    if (value == null) {
                        showErrors = true
                        focus.requestFocus()
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm(
                            value,
                            note.text
                                .toString()
                                .trim()
                                .ifBlank { null },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun CommitHeader(
    habit: Habit,
    date: LocalDate,
    currentTotal: Fixed,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(icon = habit.icon, accentColor = accent)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = habit.name,
                style = DailyCommitTheme.typography.dialogTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = formatFullDate(date).asString(),
                style = DailyCommitTheme.typography.date,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val progress = formatLoggedProgress(habit, currentTotal)
            if (progress != null) {
                Text(
                    text = progress.asString(),
                    style = DailyCommitTheme.typography.progress,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CommitActions(
    accent: Color,
    onDismiss: () -> Unit,
    onUndo: (() -> Unit)?,
    onConfirm: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DialogButton(
            label = stringResource(Res.string.quick_action_log),
            containerColor = accent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            onClick = onConfirm,
        )
        DialogButton(
            label = stringResource(Res.string.action_cancel),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            onClick = onDismiss,
        )
        if (onUndo != null) {
            DialogButton(
                label = stringResource(Res.string.commit_undo),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onUndo,
            )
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
