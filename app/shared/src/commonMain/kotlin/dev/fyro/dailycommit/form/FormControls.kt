package dev.fyro.dailycommit.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val FORM_CONTROL_SHAPE = RoundedCornerShape(DailyCommitTokens.Radius.control)
private val FIELD_MIN_HEIGHT = 52.dp
private val MULTI_LINE_MIN_HEIGHT = 72.dp
private const val MULTI_LINE_MAX_LINES = 5

/** A labelled part of the form, with an optional error right below its control. */
@Composable
internal fun FormSection(
    label: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    content: @Composable () -> Unit,
) {
    val control = remember { BringIntoViewRequester() }

    Column(
        modifier = modifier.fillMaxWidth().staysAboveKeyboard(control, errorText),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = DailyCommitTheme.typography.action,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(
            modifier = Modifier.bringIntoViewRequester(control),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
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
}

@Composable
internal fun FormTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: ImageVector? = null,
    multiLine: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    FormInput(
        state = state,
        label = label,
        textStyle = DailyCommitTheme.typography.body,
        placeholder = placeholder,
        errorText = errorText,
        keyboardOptions = keyboardOptions,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth(),
        multiLine = multiLine,
    ) { innerTextField ->
        Row(
            modifier =
                Modifier
                    .formControl(isFocused = isFocused, isError = errorText != null)
                    .heightIn(min = if (multiLine) MULTI_LINE_MIN_HEIGHT else FIELD_MIN_HEIGHT)
                    .padding(horizontal = 14.dp, vertical = if (multiLine) 12.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = if (multiLine) Alignment.Top else Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) { innerTextField() }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(DailyCommitTokens.IconSize.action),
                )
            }
        }
    }
}

/** A number that can be typed or changed in steps. */
@Composable
internal fun NumberStepperField(
    state: TextFieldState,
    label: String,
    decreaseLabel: String,
    increaseLabel: String,
    decreaseEnabled: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    StepperRow(
        decreaseLabel = decreaseLabel,
        increaseLabel = increaseLabel,
        decreaseEnabled = decreaseEnabled,
        increaseEnabled = true,
        onDecrease = onDecrease,
        onIncrease = onIncrease,
        isFocused = isFocused,
        isError = errorText != null,
    ) {
        FormInput(
            state = state,
            label = label,
            textStyle = DailyCommitTheme.typography.progressWide.copy(textAlign = TextAlign.Center),
            placeholder = "",
            errorText = errorText,
            keyboardOptions = keyboardOptions,
            interactionSource = interactionSource,
            modifier = modifier.weight(1f),
        ) { innerTextField ->
            Box(
                modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight),
                contentAlignment = Alignment.Center,
            ) { innerTextField() }
        }
    }
}

@Composable
internal fun StepperRow(
    decreaseLabel: String,
    increaseLabel: String,
    decreaseEnabled: Boolean,
    increaseEnabled: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    isFocused: Boolean = false,
    isError: Boolean = false,
    value: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier.formControl(isFocused = isFocused, isError = isError).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(DailyCommitIcons.Minus, decreaseLabel, decreaseEnabled, onDecrease)
        value()
        StepButton(DailyCommitIcons.Plus, increaseLabel, increaseEnabled, onIncrease)
    }
}

@Composable
internal fun StepButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = DailyCommitTokens.Layout.controlHeight,
    cornerRadius: Dp = 9.dp,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = MaterialTheme.colorScheme.outline,
            ),
        modifier = Modifier.size(size),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}

@Composable
internal fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> StringResource,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.formControl().padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = DailyCommitTokens.Layout.controlHeight)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(label(option)),
                    style = DailyCommitTheme.typography.action,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 1,
                    autoSize =
                        TextAutoSize.StepBased(
                            minFontSize = 8.sp,
                            maxFontSize = DailyCommitTheme.typography.action.fontSize,
                            stepSize = 0.5.sp,
                        ),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Pasted text can contain line breaks even in a single-line field. */
private val LineBreaksToSpaces =
    InputTransformation {
        val text = asCharSequence().toString()
        if ('\n' in text) replace(0, length, text.replace('\n', ' '))
    }

@Composable
internal fun FormInput(
    state: TextFieldState,
    label: String,
    textStyle: TextStyle,
    placeholder: String,
    errorText: String?,
    keyboardOptions: KeyboardOptions,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    multiLine: Boolean = false,
    decoration: @Composable (innerTextField: @Composable () -> Unit) -> Unit,
) {
    BasicTextField(
        state = state,
        inputTransformation = if (multiLine) null else LineBreaksToSpaces,
        lineLimits =
            if (multiLine) {
                TextFieldLineLimits.MultiLine(maxHeightInLines = MULTI_LINE_MAX_LINES)
            } else {
                TextFieldLineLimits.SingleLine
            },
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
        keyboardOptions = keyboardOptions,
        interactionSource = interactionSource,
        modifier =
            modifier.semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            },
        decorator = { innerTextField ->
            decoration {
                if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                innerTextField()
            }
        },
    )
}

/**
 * Scrolls the whole element above the keyboard while something in it has focus.
 *
 * A text field scrolls only its cursor, which can leave half of the field covered.
 *
 * @param control the part to show when the whole element does not fit, as in landscape.
 * @param errorText scrolls again when it changes, because the element gets taller.
 */
@Composable
internal fun Modifier.staysAboveKeyboard(
    control: BringIntoViewRequester? = null,
    errorText: String? = null,
): Modifier {
    var hasFocus by remember { mutableStateOf(false) }
    val element = remember { BringIntoViewRequester() }
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current

    if (hasFocus) {
        LaunchedEffect(errorText, keyboard, density) {
            snapshotFlow { keyboard.getBottom(density) }.collectLatest {
                // The form gets its new height in the next layout.
                withFrameNanos {}
                element.bringIntoView()
                control?.bringIntoView()
            }
        }
    }

    return bringIntoViewRequester(element).onFocusChanged { hasFocus = it.hasFocus }
}

@Composable
private fun Modifier.formControl(
    isFocused: Boolean = false,
    isError: Boolean = false,
): Modifier {
    val borderColor =
        when {
            isError -> MaterialTheme.colorScheme.error
            isFocused -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    return fillMaxWidth()
        .heightIn(min = FIELD_MIN_HEIGHT)
        .clip(FORM_CONTROL_SHAPE)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .border(DailyCommitTokens.Layout.borderWidth, borderColor, FORM_CONTROL_SHAPE)
}
