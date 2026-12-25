package dev.fyro.dailycommit.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.details.formatHabitTarget
import dev.fyro.dailycommit.details.hasDailyAmount
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.form.FORM_CONTROL_SHAPE
import dev.fyro.dailycommit.form.FormSheet
import dev.fyro.dailycommit.form.SheetPrimaryButton
import dev.fyro.dailycommit.form.SheetStep
import dev.fyro.dailycommit.form.parseAmount
import dev.fyro.dailycommit.form.staysAboveKeyboard
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_cancel
import dev.fyro.dailycommit.resources.action_close
import dev.fyro.dailycommit.resources.action_save_changes
import dev.fyro.dailycommit.resources.entry_check_in
import dev.fyro.dailycommit.resources.entry_check_in_done
import dev.fyro.dailycommit.resources.entry_check_in_not_done
import dev.fyro.dailycommit.resources.entry_clear
import dev.fyro.dailycommit.resources.entry_set_to_goal
import dev.fyro.dailycommit.resources.entry_switch_off
import dev.fyro.dailycommit.resources.entry_switch_on
import dev.fyro.dailycommit.resources.entry_total
import dev.fyro.dailycommit.resources.entry_total_complete
import dev.fyro.dailycommit.resources.entry_total_none
import dev.fyro.dailycommit.resources.entry_total_partial
import dev.fyro.dailycommit.resources.entry_total_with_unit
import dev.fyro.dailycommit.resources.form_amount_error
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.formatFullDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val DONE_SWITCH_HEIGHT = 50.dp

/** Everything that was logged on one day. Changes nothing until the user saves. */
@Composable
fun DayEntrySheet(
    entry: DayEntryUiState,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (total: Fixed, note: String) -> Unit,
) {
    // Two quick taps can open another day in the same sheet, which must not keep the draft of the first one.
    key(entry.habit.id, entry.date) {
        // Kept outside the sheet, so that both survive a rotation.
        val amount = rememberTextFieldState(entry.total.toString())
        val note = rememberTextFieldState(entry.note)

        FormSheet(onDismiss = onDismiss) { close ->
            DayEntryForm(
                entry = entry,
                title = formatFullDate(entry.date, today).asString(),
                amount = amount,
                note = note,
                onClose = close,
                onSave = onSave,
            )
        }
    }
}

@Composable
private fun DayEntryForm(
    entry: DayEntryUiState,
    title: String,
    amount: TextFieldState,
    note: TextFieldState,
    onClose: () -> Unit,
    onSave: (total: Fixed, note: String) -> Unit,
) {
    val habit = entry.habit
    val total = parseAmount(amount.text.toString())
    var showErrors by rememberSaveable { mutableStateOf(false) }
    // Saving takes a moment, and a second tap would replace the day twice.
    var isSubmitted by remember { mutableStateOf(false) }
    val amountFocus = remember { FocusRequester() }

    SheetStep(
        title = title,
        closeLabel = stringResource(Res.string.action_close),
        onClose = onClose,
        titleStyle = DailyCommitTheme.typography.dialogTitle,
    ) {
        HabitRow(habit)

        if (habit.type == HabitType.BOOLEAN) {
            EntryCard(
                label = stringResource(Res.string.entry_check_in),
                status =
                    stringResource(
                        if (total == Fixed.ZERO) Res.string.entry_check_in_not_done else Res.string.entry_check_in_done,
                    ),
            ) {
                DoneSwitch(
                    isDone = total != Fixed.ZERO,
                    accentColor = habit.color.toAccentColor(DailyCommitTheme.isDark),
                    onChange = { isDone -> amount.setTextAndPlaceCursorAtEnd(if (isDone) "1" else "0") },
                )
            }
        } else {
            val error = if (showErrors && total == null) stringResource(Res.string.form_amount_error) else null
            EntryCard(
                label = stringResource(Res.string.entry_total),
                status = total?.let { stringResource(totalStatus(habit, it)) }.orEmpty(),
                modifier = Modifier.staysAboveKeyboard(errorText = error),
            ) {
                EntryAmountField(
                    label =
                        habit.unit?.let { stringResource(Res.string.entry_total_with_unit, it) }
                            ?: stringResource(Res.string.entry_total),
                    amount = amount,
                    unit = habit.unit,
                    errorText = error,
                    focus = amountFocus,
                )
                QuickAmounts(habit = habit, onSelect = { amount.setTextAndPlaceCursorAtEnd(it.toString()) })
            }
        }

        EntryNoteField(note, warnIfNotSaved = total == Fixed.ZERO)

        Actions(
            onCancel = onClose,
            onSave = {
                if (total == null) {
                    showErrors = true
                    amountFocus.requestFocus()
                } else if (!isSubmitted) {
                    isSubmitted = true
                    onSave(total, note.text.toString())
                }
            },
        )
    }
}

@Composable
private fun HabitRow(habit: Habit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(icon = habit.icon, accentColor = habit.color.toAccentColor(DailyCommitTheme.isDark))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = habit.name,
                style = DailyCommitTheme.typography.cardTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatHabitTarget(habit).asString(),
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DoneSwitch(
    isDone: Boolean,
    accentColor: Color,
    onChange: (Boolean) -> Unit,
) {
    val contentColor = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = DONE_SWITCH_HEIGHT)
                .clip(FORM_CONTROL_SHAPE)
                .background(if (isDone) accentColor else MaterialTheme.colorScheme.surfaceContainer)
                .toggleable(value = isDone, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isDone) {
            Icon(
                imageVector = DailyCommitIcons.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
        }
        Text(
            text = stringResource(if (isDone) Res.string.entry_switch_on else Res.string.entry_switch_off),
            style = DailyCommitTheme.typography.actionWide,
            color = contentColor,
        )
    }
}

@Composable
private fun QuickAmounts(
    habit: Habit,
    onSelect: (Fixed) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickAmountButton(
            label = stringResource(Res.string.entry_clear),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = { onSelect(Fixed.ZERO) },
            modifier = Modifier.weight(1f),
        )
        if (habit.hasDailyAmount) {
            QuickAmountButton(
                label = stringResource(Res.string.entry_set_to_goal),
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = { onSelect(habit.targetValue) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickAmountButton(
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = contentColor,
            ),
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight),
    ) {
        Text(text = label, style = DailyCommitTheme.typography.action)
    }
}

@Composable
private fun Actions(
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onCancel,
            shape = FORM_CONTROL_SHAPE,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = DailyCommitTokens.Layout.primaryActionHeight),
        ) {
            Text(text = stringResource(Res.string.action_cancel), style = DailyCommitTheme.typography.actionWide)
        }
        SheetPrimaryButton(
            label = stringResource(Res.string.action_save_changes),
            onClick = onSave,
            icon = null,
            modifier = Modifier.weight(2f),
        )
    }
}

private fun totalStatus(
    habit: Habit,
    total: Fixed,
): StringResource =
    when {
        total == Fixed.ZERO -> Res.string.entry_total_none
        habit.isGoalMet(total) -> Res.string.entry_total_complete
        else -> Res.string.entry_total_partial
    }
