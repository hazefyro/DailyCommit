package dev.fyro.dailycommit.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.sync_enabled
import dev.fyro.dailycommit.resources.sync_failed
import dev.fyro.dailycommit.resources.sync_failed_message
import dev.fyro.dailycommit.resources.sync_keeps_running
import dev.fyro.dailycommit.resources.sync_ready
import dev.fyro.dailycommit.resources.sync_start_failed
import dev.fyro.dailycommit.resources.sync_start_with_computer
import dev.fyro.dailycommit.resources.sync_starting
import dev.fyro.dailycommit.resources.sync_status
import dev.fyro.dailycommit.resources.sync_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Without a control sync is always off. */
@Composable
internal fun SyncControl?.collectState(): State<SyncState> =
    this?.state?.collectAsState() ?: remember { mutableStateOf(SyncState()) }

private val SyncStatus.label: StringResource
    get() =
        when (this) {
            SyncStatus.STARTING -> Res.string.sync_starting
            SyncStatus.READY -> Res.string.sync_ready
            SyncStatus.FAILED -> Res.string.sync_failed
        }

/** What to know or do while sync is on. */
private val SyncState.hint: StringResource?
    get() =
        when {
            !isOn -> null
            status == SyncStatus.FAILED -> Res.string.sync_failed_message
            keepsRunning -> Res.string.sync_keeps_running
            else -> null
        }

@Composable
internal fun SyncSection(
    state: SyncState,
    control: SyncControl,
) {
    SettingsSection(title = stringResource(Res.string.sync_title)) {
        SettingsGroup {
            SettingsSwitchRow(
                icon = DailyCommitIcons.Smartphone,
                label = stringResource(Res.string.sync_enabled),
                isOn = state.isOn,
                onChange = control::setOn,
            )
            if (state.isOn) {
                SettingsDivider()
                SettingsRow(
                    icon = DailyCommitIcons.Refresh,
                    label = stringResource(Res.string.sync_status),
                    value = stringResource(state.status.label),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (state.startsWithComputer != null) {
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = DailyCommitIcons.Power,
                        label = stringResource(Res.string.sync_start_with_computer),
                        isOn = state.startsWithComputer,
                        onChange = control::setStartsWithComputer,
                    )
                }
            }
        }
        state.hint?.let { hint ->
            Text(
                text = stringResource(hint),
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

/** Says why the switch went back. */
@Composable
internal fun SyncFeedback(
    state: SyncState,
    control: SyncControl,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(state.couldNotChangeStart) {
        if (!state.couldNotChangeStart) return@LaunchedEffect
        snackbarHostState.showSnackbar(getString(Res.string.sync_start_failed), duration = SnackbarDuration.Long)
        control.dismissMessage()
    }
}
