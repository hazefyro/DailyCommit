package dev.fyro.dailycommit.settings

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.updates_automatic
import dev.fyro.dailycommit.resources.updates_available
import dev.fyro.dailycommit.resources.updates_check
import dev.fyro.dailycommit.resources.updates_checking
import dev.fyro.dailycommit.resources.updates_failed
import dev.fyro.dailycommit.resources.updates_title
import dev.fyro.dailycommit.resources.updates_up_to_date
import dev.fyro.dailycommit.updates.LATEST_RELEASE_PAGE
import dev.fyro.dailycommit.updates.UpdateMessage
import dev.fyro.dailycommit.updates.UpdateUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun UpdatesSection(
    state: UpdateUiState,
    actions: UpdateActions,
    onOpenLink: (String) -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.updates_title)) {
        SettingsGroup {
            if (state.availableVersion != null) {
                SettingsRow(
                    icon = DailyCommitIcons.Download,
                    label = stringResource(Res.string.updates_available, state.availableVersion),
                    action = RowAction.OPEN_BROWSER,
                    // Says it aloud when the row shows up after "Check now".
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    onClick = { onOpenLink(LATEST_RELEASE_PAGE) },
                )
                SettingsDivider()
            }
            SettingsSwitchRow(
                icon = DailyCommitIcons.Refresh,
                label = stringResource(Res.string.updates_automatic),
                isOn = state.isAutomatic,
                onChange = actions.onSetAutomatic,
            )
            SettingsDivider()
            SettingsRow(
                icon = DailyCommitIcons.Search,
                label = stringResource(Res.string.updates_check),
                value = if (state.isChecking) stringResource(Res.string.updates_checking) else null,
                action = RowAction.RUN,
                onClick = actions.onCheckNow,
            )
        }
    }
}

internal val UpdateMessage.text: StringResource
    get() =
        when (this) {
            UpdateMessage.UP_TO_DATE -> Res.string.updates_up_to_date
            UpdateMessage.FAILED -> Res.string.updates_failed
        }

/** Tells how a check that the user asked for went. */
@Composable
internal fun UpdateFeedback(
    state: UpdateUiState,
    actions: UpdateActions,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(getString(message.text), duration = SnackbarDuration.Long)
        actions.onDismissMessage()
    }
}
