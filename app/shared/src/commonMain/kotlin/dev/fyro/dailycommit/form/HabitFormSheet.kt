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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_close
import dev.fyro.dailycommit.resources.appearance_summary
import dev.fyro.dailycommit.resources.appearance_title
import dev.fyro.dailycommit.resources.form_amount_error
import dev.fyro.dailycommit.resources.form_description
import dev.fyro.dailycommit.resources.form_description_spoken
import dev.fyro.dailycommit.resources.form_frequency
import dev.fyro.dailycommit.resources.form_frequency_daily
import dev.fyro.dailycommit.resources.form_frequency_decrease
import dev.fyro.dailycommit.resources.form_frequency_increase
import dev.fyro.dailycommit.resources.form_frequency_none
import dev.fyro.dailycommit.resources.form_frequency_weekly
import dev.fyro.dailycommit.resources.form_name
import dev.fyro.dailycommit.resources.form_name_error
import dev.fyro.dailycommit.resources.form_name_example
import dev.fyro.dailycommit.resources.form_target
import dev.fyro.dailycommit.resources.form_target_decrease
import dev.fyro.dailycommit.resources.form_target_increase
import dev.fyro.dailycommit.resources.form_type
import dev.fyro.dailycommit.resources.form_type_check
import dev.fyro.dailycommit.resources.form_type_count
import dev.fyro.dailycommit.resources.form_type_history
import dev.fyro.dailycommit.resources.form_type_measure
import dev.fyro.dailycommit.resources.form_unit
import dev.fyro.dailycommit.resources.form_unit_example
import dev.fyro.dailycommit.resources.goal_times_a_week
import dev.fyro.dailycommit.text.label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Form for a new or an existing habit.
 *
 * @param onSubmit receives the draft only when it is valid.
 * @param existingHabitActions null for a new habit.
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
    // Kept outside the sheet, so that both survive a rotation and the app lock.
    val formState = rememberHabitFormState(initialDraft, hasChosenIcon = existingHabitActions != null)
    // Null while the step is closed, so that it always opens with the draft.
    var appearance by rememberSaveable(stateSaver = AppearanceChoice.Saver) { mutableStateOf(null) }

    FormSheet(onDismiss = onDismiss, dismissOnBackPress = appearance == null) { close ->
        val choice = appearance
        if (choice != null) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                onBackCompleted = { appearance = null },
            )
            HabitAppearanceStep(
                draft = formState.draft,
                choice = choice,
                iconSearch = formState.iconSearch,
                onCancel = { appearance = null },
                onDone = {
                    formState.chooseAppearance(choice.icon, choice.color, iconChosen = choice.isIconPicked)
                    appearance = null
                },
            )
        } else {
            HabitFormStep(
                title = title,
                submitLabel = submitLabel,
                state = formState,
                initialDraft = initialDraft,
                onPickAppearance = { appearance = formState.draft.run { AppearanceChoice(icon, color) } },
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
    initialDraft: HabitDraft,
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

    SheetStep(title = title, closeLabel = stringResource(Res.string.action_close), onClose = onClose) {
        AppearanceRow(draft = draft, onClick = onPickAppearance)

        val nameError = if (showErrors && !draft.isNameValid) stringResource(Res.string.form_name_error) else null
        FormSection(label = stringResource(Res.string.form_name), errorText = nameError) {
            FormTextField(
                state = state.name,
                label = stringResource(Res.string.form_name),
                placeholder = stringResource(Res.string.form_name_example),
                errorText = nameError,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                trailingIcon = DailyCommitIcons.Edit,
                modifier = Modifier.focusRequester(nameFocus),
            )
        }

        FormSection(label = stringResource(Res.string.form_description)) {
            FormTextField(
                state = state.description,
                label = stringResource(Res.string.form_description_spoken),
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = if (draft.hasTarget) ImeAction.Next else ImeAction.Done,
                    ),
                trailingIcon = DailyCommitIcons.Edit,
            )
        }

        val isExistingHabit = existingHabitActions != null
        FormSection(label = stringResource(Res.string.form_type)) {
            SegmentedChoice(
                options = HabitType.entries,
                selected = draft.type,
                label = ::habitTypeLabel,
                onSelect = { state.draft = if (isExistingHabit) draft.copy(type = it) else draft.withType(it) },
            )
            if (isExistingHabit && draft.changesHistoryOf(initialDraft)) {
                Text(
                    text = stringResource(Res.string.form_type_history),
                    style = DailyCommitTheme.typography.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
        title = stringResource(Res.string.appearance_title),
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
                text =
                    stringResource(
                        Res.string.appearance_summary,
                        stringResource(draft.icon.label),
                        stringResource(draft.color.label),
                    ),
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
        if (showErrors && !draft.isTargetValid) stringResource(Res.string.form_amount_error) else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        FormSection(
            label = stringResource(Res.string.form_target),
            errorText = targetError,
            modifier = Modifier.weight(3f),
        ) {
            NumberStepperField(
                state = state.target,
                label = stringResource(Res.string.form_target),
                decreaseLabel = stringResource(Res.string.form_target_decrease),
                increaseLabel = stringResource(Res.string.form_target_increase),
                decreaseEnabled = draft.canDecreaseTarget,
                onDecrease = { state.draft = draft.decreaseTarget() },
                onIncrease = { state.draft = draft.increaseTarget() },
                errorText = targetError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.focusRequester(targetFocus),
            )
        }
        FormSection(label = stringResource(Res.string.form_unit), modifier = Modifier.weight(2f)) {
            FormTextField(
                state = state.unit,
                label = stringResource(Res.string.form_unit),
                placeholder = stringResource(Res.string.form_unit_example),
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
    FormSection(label = stringResource(Res.string.form_frequency)) {
        SegmentedChoice(
            options = FrequencyChoice.entries,
            selected = draft.frequencyChoice,
            label = ::frequencyLabel,
            onSelect = { onDraftChange(draft.copy(frequencyChoice = it)) },
        )
        if (draft.frequencyChoice == FrequencyChoice.WEEKLY) {
            val range = HabitFrequency.Weekly.TIMES_RANGE
            StepperRow(
                decreaseLabel = stringResource(Res.string.form_frequency_decrease),
                increaseLabel = stringResource(Res.string.form_frequency_increase),
                decreaseEnabled = draft.weeklyTimes > range.first,
                increaseEnabled = draft.weeklyTimes < range.last,
                onDecrease = { onDraftChange(draft.copy(weeklyTimes = draft.weeklyTimes - 1)) },
                onIncrease = { onDraftChange(draft.copy(weeklyTimes = draft.weeklyTimes + 1)) },
            ) {
                Text(
                    text = pluralStringResource(Res.plurals.goal_times_a_week, draft.weeklyTimes, draft.weeklyTimes),
                    style = DailyCommitTheme.typography.body,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun habitTypeLabel(type: HabitType): StringResource =
    when (type) {
        HabitType.BOOLEAN -> Res.string.form_type_check
        HabitType.COUNT -> Res.string.form_type_count
        HabitType.MEASURABLE -> Res.string.form_type_measure
    }

private fun frequencyLabel(choice: FrequencyChoice): StringResource =
    when (choice) {
        FrequencyChoice.DAILY -> Res.string.form_frequency_daily
        FrequencyChoice.WEEKLY -> Res.string.form_frequency_weekly
        FrequencyChoice.NONE -> Res.string.form_frequency_none
    }
