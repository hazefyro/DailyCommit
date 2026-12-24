package dev.fyro.dailycommit.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.reminders.ReminderAccess

/**
 * Form for a new or an existing habit.
 *
 * @param onSubmit receives the draft only when it is valid.
 * @param existingHabitActions null for a new habit. The type can be chosen only for a new habit.
 * @param reminderAccess null hides the reminder, for platforms that cannot show one.
 */
@Composable
fun HabitFormSheet(
    title: String,
    submitLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (HabitDraft) -> Unit,
    initialDraft: HabitDraft = HabitDraft(),
    existingHabitActions: ExistingHabitActions? = null,
    reminderAccess: ReminderAccess? = null,
) {
    // Kept outside the sheet, so that both survive a rotation.
    val formState = rememberHabitFormState(initialDraft, hasChosenIcon = existingHabitActions != null)
    var isPickingAppearance by rememberSaveable { mutableStateOf(false) }

    FormSheet(onDismiss = onDismiss, dismissOnBackPress = !isPickingAppearance) { close ->
        if (isPickingAppearance) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                onBackCompleted = { isPickingAppearance = false },
            )
            HabitAppearanceStep(
                draft = formState.draft,
                onCancel = { isPickingAppearance = false },
                onDone = { icon, color, iconChosen ->
                    formState.chooseAppearance(icon = icon, color = color, iconChosen = iconChosen)
                    isPickingAppearance = false
                },
            )
        } else {
            HabitFormStep(
                title = title,
                submitLabel = submitLabel,
                state = formState,
                onPickAppearance = { isPickingAppearance = true },
                onClose = close,
                onSubmit = { onSubmit(formState.draft) },
                existingHabitActions = existingHabitActions,
                reminderAccess = reminderAccess,
            )
        }
    }
}

@Composable
internal fun HabitFormStep(
    title: String,
    submitLabel: String,
    state: HabitFormState,
    onPickAppearance: () -> Unit,
    onClose: () -> Unit,
    onSubmit: () -> Unit,
    existingHabitActions: ExistingHabitActions? = null,
    reminderAccess: ReminderAccess? = null,
) {
    val draft = state.draft
    var showErrors by rememberSaveable { mutableStateOf(false) }
    // Saving takes a moment, and a second tap would create the habit twice.
    var isSubmitted by remember { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val targetFocus = remember { FocusRequester() }

    SheetStep(title = title, closeLabel = "Close", onClose = onClose) {
        AppearanceRow(draft = draft, onClick = onPickAppearance)

        val nameError = if (showErrors && !draft.isNameValid) "Enter a name" else null
        FormSection(label = "Name", errorText = nameError) {
            FormTextField(
                state = state.name,
                label = "Name",
                placeholder = "Read a book",
                errorText = nameError,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                trailingIcon = DailyCommitIcons.Edit,
                modifier = Modifier.focusRequester(nameFocus),
            )
        }

        FormSection(label = "Description (optional)") {
            FormTextField(
                state = state.description,
                label = "Description, optional",
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = if (draft.hasTarget) ImeAction.Next else ImeAction.Done,
                    ),
                trailingIcon = DailyCommitIcons.Edit,
            )
        }

        if (existingHabitActions == null) {
            FormSection(label = "Type") {
                SegmentedChoice(
                    options = HabitType.entries,
                    selected = draft.type,
                    label = ::habitTypeLabel,
                    onSelect = { state.draft = draft.withType(it) },
                )
            }
        }

        if (draft.hasTarget) {
            TargetFields(
                state = state,
                showErrors = showErrors,
                targetFocus = targetFocus,
            )
        }

        FrequencyFields(draft = draft, onDraftChange = { state.draft = it })

        if (reminderAccess != null) {
            ReminderFields(draft = draft, access = reminderAccess, onDraftChange = { state.draft = it })
        }

        if (existingHabitActions != null) {
            ExistingHabitSection(actions = existingHabitActions)
        }

        SheetPrimaryButton(
            label = submitLabel,
            onClick = {
                when {
                    draft.isValid -> {
                        if (!isSubmitted) {
                            isSubmitted = true
                            onSubmit()
                        }
                    }

                    else -> {
                        showErrors = true
                        if (draft.isNameValid) targetFocus.requestFocus() else nameFocus.requestFocus()
                    }
                }
            },
        )
    }
}

@Composable
private fun AppearanceRow(
    draft: HabitDraft,
    onClick: () -> Unit,
) {
    AppearanceSummary(
        draft = draft,
        title = "Icon and color",
        modifier = Modifier.clip(FORM_CONTROL_SHAPE).clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = DailyCommitIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}

/** The icon and color of the draft next to a title. */
@Composable
internal fun AppearanceSummary(
    draft: HabitDraft,
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val darkTheme = DailyCommitTheme.isDark
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(FORM_CONTROL_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(
            icon = draft.icon,
            accentColor = draft.color.toAccentColor(darkTheme),
            solid = true,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = DailyCommitTheme.typography.actionWide,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${draft.icon.displayName}, ${draft.color.displayName}",
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
private fun TargetFields(
    state: HabitFormState,
    showErrors: Boolean,
    targetFocus: FocusRequester,
) {
    val draft = state.draft
    val targetError =
        if (showErrors && !draft.isTargetValid) AMOUNT_ERROR else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        FormSection(label = "Daily target", errorText = targetError, modifier = Modifier.weight(3f)) {
            NumberStepperField(
                state = state.target,
                label = "Daily target",
                decreaseEnabled = draft.canDecreaseTarget,
                onDecrease = { state.draft = draft.decreaseTarget() },
                onIncrease = { state.draft = draft.increaseTarget() },
                errorText = targetError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.focusRequester(targetFocus),
            )
        }
        FormSection(label = "Unit", modifier = Modifier.weight(2f)) {
            FormTextField(
                state = state.unit,
                label = "Unit",
                placeholder = "pages",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
        }
    }
}

@Composable
private fun FrequencyFields(
    draft: HabitDraft,
    onDraftChange: (HabitDraft) -> Unit,
) {
    FormSection(label = "Frequency") {
        SegmentedChoice(
            options = FrequencyChoice.entries,
            selected = draft.frequencyChoice,
            label = ::frequencyLabel,
            onSelect = { onDraftChange(draft.copy(frequencyChoice = it)) },
        )
        if (draft.frequencyChoice == FrequencyChoice.WEEKLY) {
            val range = HabitFrequency.Weekly.TIMES_RANGE
            StepperRow(
                decreaseLabel = "Fewer times a week",
                increaseLabel = "More times a week",
                decreaseEnabled = draft.weeklyTimes > range.first,
                increaseEnabled = draft.weeklyTimes < range.last,
                onDecrease = { onDraftChange(draft.copy(weeklyTimes = draft.weeklyTimes - 1)) },
                onIncrease = { onDraftChange(draft.copy(weeklyTimes = draft.weeklyTimes + 1)) },
            ) {
                Text(
                    text = weeklyTimesLabel(draft.weeklyTimes),
                    style = DailyCommitTheme.typography.body,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal fun weeklyTimesLabel(times: Int): String = if (times == 1) "Once a week" else "$times times a week"

private fun habitTypeLabel(type: HabitType): String =
    when (type) {
        HabitType.BOOLEAN -> "Check"
        HabitType.COUNT -> "Count"
        HabitType.MEASURABLE -> "Measure"
    }

private fun frequencyLabel(choice: FrequencyChoice): String =
    when (choice) {
        FrequencyChoice.DAILY -> "Every day"
        FrequencyChoice.WEEKLY -> "Weekly"
        FrequencyChoice.NONE -> "No goal"
    }
