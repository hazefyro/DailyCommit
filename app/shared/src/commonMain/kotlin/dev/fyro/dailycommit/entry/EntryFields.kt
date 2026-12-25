package dev.fyro.dailycommit.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.form.FormInput
import dev.fyro.dailycommit.form.FormSection
import dev.fyro.dailycommit.form.FormTextField
import dev.fyro.dailycommit.form.StepButton
import dev.fyro.dailycommit.form.canDecreaseAmount
import dev.fyro.dailycommit.form.decreaseAmount
import dev.fyro.dailycommit.form.increaseAmount
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.entry_decrease
import dev.fyro.dailycommit.resources.entry_increase
import dev.fyro.dailycommit.resources.entry_note
import dev.fyro.dailycommit.resources.entry_note_not_saved
import dev.fyro.dailycommit.resources.entry_note_spoken
import org.jetbrains.compose.resources.stringResource

private val STEP_BUTTON_SIZE = 48.dp
private val STEP_BUTTON_RADIUS = 14.dp
private const val LONG_AMOUNT_LENGTH = 8

@Composable
internal fun EntryCard(
    label: String,
    status: String? = null,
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
            if (status != null) {
                Text(
                    text = status,
                    style = DailyCommitTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        content()
    }
}

@Composable
internal fun EntryAmountField(
    label: String,
    amount: TextFieldState,
    unit: String?,
    errorText: String?,
    focus: FocusRequester,
    decreaseLabel: String = stringResource(Res.string.entry_decrease),
    increaseLabel: String = stringResource(Res.string.entry_increase),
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
            label = decreaseLabel,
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
                label = label,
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
            label = increaseLabel,
            enabled = true,
            onClick = { amount.setTextAndPlaceCursorAtEnd(increaseAmount(text)) },
            size = STEP_BUTTON_SIZE,
            cornerRadius = STEP_BUTTON_RADIUS,
        )
    }
    if (errorText != null) {
        Text(
            text = errorText,
            style = DailyCommitTheme.typography.label,
            color = MaterialTheme.colorScheme.error,
            // The field itself announces the error.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
internal fun EntryNoteField(
    note: TextFieldState,
    warnIfNotSaved: Boolean = false,
) {
    FormSection(label = stringResource(Res.string.entry_note)) {
        FormTextField(
            state = note,
            label = stringResource(Res.string.entry_note_spoken),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            multiLine = true,
        )
        if (warnIfNotSaved && note.text.isNotBlank()) {
            Text(
                text = stringResource(Res.string.entry_note_not_saved),
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
