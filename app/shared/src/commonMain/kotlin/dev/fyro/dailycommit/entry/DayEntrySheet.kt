package dev.fyro.dailycommit.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import dev.fyro.dailycommit.form.FormInput
import dev.fyro.dailycommit.form.FormSection
import dev.fyro.dailycommit.form.FormSheet
import dev.fyro.dailycommit.form.FormTextField
import dev.fyro.dailycommit.form.SheetPrimaryButton
import dev.fyro.dailycommit.form.SheetStep
import dev.fyro.dailycommit.form.StepButton
import dev.fyro.dailycommit.form.canDecreaseAmount
import dev.fyro.dailycommit.form.decreaseAmount
import dev.fyro.dailycommit.form.increaseAmount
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
import dev.fyro.dailycommit.resources.entry_decrease
import dev.fyro.dailycommit.resources.entry_increase
import dev.fyro.dailycommit.resources.entry_note
import dev.fyro.dailycommit.resources.entry_note_not_saved
import dev.fyro.dailycommit.resources.entry_note_spoken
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

private val STEP_BUTTON_SIZE = 48.dp
private val STEP_BUTTON_RADIUS = 14.dp
private const val LONG_AMOUNT_LENGTH = 8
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
                AmountRow(amount = amount, unit = habit.unit, errorText = error, focus = amountFocus)
                if (error != null) {
                    Text(
                        text = error,
                        style = DailyCommitTheme.typography.label,
                        color = MaterialTheme.colorScheme.error,
                        // The field itself announces the error.
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                QuickAmounts(habit = habit, onSelect = { amount.setTextAndPlaceCursorAtEnd(it.toString()) })
            }
        }

        FormSection(label = stringResource(Res.string.entry_note)) {
            FormTextField(
                state = note,
                label = stringResource(Res.string.entry_note_spoken),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                multiLine = true,
            )
            if (total == Fixed.ZERO && note.text.isNotBlank()) {
                Text(
                    text = stringResource(Res.string.entry_note_not_saved),
                    style = DailyCommitTheme.typography.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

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
private fun EntryCard(
    label: String,
    status: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = label,
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = status,
                style = DailyCommitTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        content()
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
private fun AmountRow(
    amount: TextFieldState,
    unit: String?,
    errorText: String?,
    focus: FocusRequester,
) {
    val text = amount.text.toString()
    // A long number must stay readable to its last digit, also with larger text.
    val isLong = text.length * LocalDensity.current.fontScale > LONG_AMOUNT_LENGTH
    val textStyle = if (isLong) DailyCommitTheme.typography.stat else DailyCommitTheme.typography.amount
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(
            icon = DailyCommitIcons.Minus,
            label = stringResource(Res.string.entry_decrease),
            enabled = canDecreaseAmount(text),
            onClick = { amount.setTextAndPlaceCursorAtEnd(decreaseAmount(text)) },
            size = STEP_BUTTON_SIZE,
            cornerRadius = STEP_BUTTON_RADIUS,
        )
        Row(
            // The number is narrow, so a tap next to it also starts editing.
            modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = STEP_BUTTON_SIZE)
                    .pointerInput(focus) { detectTapGestures { focus.requestFocus() } },
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormInput(
                state = amount,
                label =
                    unit?.let { stringResource(Res.string.entry_total_with_unit, it) }
                        ?: stringResource(Res.string.entry_total),
                textStyle = textStyle.copy(textAlign = TextAlign.End),
                placeholder = "0",
                errorText = errorText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                interactionSource = remember { MutableInteractionSource() },
                modifier =
                    Modifier
                        .width(IntrinsicSize.Min)
                        .focusRequester(focus),
            ) { innerTextField -> Box(contentAlignment = Alignment.CenterEnd) { innerTextField() } }
            if (unit != null) {
                Text(
                    text = unit,
                    style = DailyCommitTheme.typography.option,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {},
                )
            }
        }
        StepButton(
            icon = DailyCommitIcons.Plus,
            label = stringResource(Res.string.entry_increase),
            enabled = true,
            onClick = { amount.setTextAndPlaceCursorAtEnd(increaseAmount(text)) },
            size = STEP_BUTTON_SIZE,
            cornerRadius = STEP_BUTTON_RADIUS,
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
