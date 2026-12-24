package dev.fyro.dailycommit.form

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.AppDialog
import dev.fyro.dailycommit.components.AppSwitch
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.DialogButton
import dev.fyro.dailycommit.components.destructiveColor
import dev.fyro.dailycommit.reminders.ReminderAccess
import dev.fyro.dailycommit.reminders.formatReminderTime
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_cancel
import dev.fyro.dailycommit.resources.reminder_blocked_action
import dev.fyro.dailycommit.resources.reminder_blocked_message
import dev.fyro.dailycommit.resources.reminder_blocked_title
import dev.fyro.dailycommit.resources.reminder_time
import dev.fyro.dailycommit.resources.reminder_time_action
import dev.fyro.dailycommit.resources.reminder_time_title
import dev.fyro.dailycommit.resources.reminder_title
import dev.fyro.dailycommit.text.asString
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private val ROW_HEIGHT = 52.dp
private val ROW_PADDING = 14.dp
private val ROW_GAP = 12.dp

@Composable
internal fun ReminderFields(
    draft: HabitDraft,
    access: ReminderAccess,
    onDraftChange: (HabitDraft) -> Unit,
) {
    var isPickingTime by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(FORM_CONTROL_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        ReminderSwitchRow(
            isOn = draft.hasReminder,
            onChange = { isOn ->
                onDraftChange(draft.copy(hasReminder = isOn))
                if (isOn) access.onRequestPermission()
            },
        )
        if (draft.hasReminder) {
            GroupDivider()
            ReminderTimeRow(
                time = formatReminderTime(draft.reminderTime, access.is24Hour).asString(),
                onClick = { isPickingTime = true },
            )
            if (access.isBlocked) {
                GroupDivider()
                BlockedNotice(onOpenSettings = access.onOpenSettings)
            }
        }
    }

    if (isPickingTime) {
        ReminderTimeDialog(
            initialTime = draft.reminderTime,
            is24Hour = access.is24Hour,
            onConfirm = { time ->
                isPickingTime = false
                onDraftChange(draft.copy(reminderTime = time))
            },
            onDismiss = { isPickingTime = false },
        )
    }
}

@Composable
private fun ReminderSwitchRow(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ReminderRow(modifier = Modifier.toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)) {
        Icon(
            imageVector = DailyCommitIcons.Bell,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
        RowLabel(stringResource(Res.string.reminder_title))
        AppSwitch(isOn)
    }
}

@Composable
private fun ReminderTimeRow(
    time: String,
    onClick: () -> Unit,
) {
    ReminderRow(modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        // Aligns the label with the one above.
        Spacer(modifier = Modifier.width(DailyCommitTokens.IconSize.action))
        RowLabel(stringResource(Res.string.reminder_time))
        Text(
            text = time,
            style = DailyCommitTheme.typography.progressWide,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Icon(
            imageVector = DailyCommitIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}

@Composable
private fun BlockedNotice(onOpenSettings: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(ROW_PADDING)
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
    ) {
        Icon(
            imageVector = DailyCommitIcons.BellOff,
            contentDescription = null,
            tint = destructiveColor(),
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.reminder_blocked_title),
                    style = DailyCommitTheme.typography.action,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.reminder_blocked_message),
                    style = DailyCommitTheme.typography.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(9.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                border = BorderStroke(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outline),
                modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight),
            ) {
                Text(
                    text = stringResource(Res.string.reminder_blocked_action),
                    style = DailyCommitTheme.typography.action,
                )
            }
        }
    }
}

@Composable
private fun ReminderTimeDialog(
    initialTime: LocalTime,
    is24Hour: Boolean,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state =
        rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = is24Hour,
        )

    // The picker with AM and PM needs almost the whole width of a small phone.
    AppDialog(onDismiss = onDismiss, margin = DailyCommitTokens.Layout.pageInset) {
        Text(
            text = stringResource(Res.string.reminder_time_title),
            style = DailyCommitTheme.typography.dialogTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        MaterialTheme(
            typography =
                MaterialTheme.typography.copy(
                    displayLarge = DailyCommitTheme.typography.amount,
                    bodyLarge = DailyCommitTheme.typography.progressWide,
                ),
        ) {
            TimePicker(
                state = state,
                layoutType = TimePickerLayoutType.Vertical,
                colors =
                    TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        clockDialContentColor = MaterialTheme.colorScheme.onSurface,
                        clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        periodSelectorBorderColor = MaterialTheme.colorScheme.outline,
                        periodSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        periodSelectorContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        timeSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        timeSelectorContentColor = MaterialTheme.colorScheme.onSurface,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialogButton(
                label = stringResource(Res.string.reminder_time_action),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { onConfirm(LocalTime(state.hour, state.minute)) },
            )
            DialogButton(
                label = stringResource(Res.string.action_cancel),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ReminderRow(
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(horizontal = ROW_PADDING),
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun RowScope.RowLabel(text: String) {
    Text(
        text = text,
        style = DailyCommitTheme.typography.action,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = ROW_PADDING),
        thickness = DailyCommitTokens.Layout.borderWidth,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
