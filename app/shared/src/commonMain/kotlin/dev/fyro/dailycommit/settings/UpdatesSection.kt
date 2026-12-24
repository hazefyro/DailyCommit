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
import dev.fyro.dailycommit.updates.LATEST_RELEASE_PAGE
import dev.fyro.dailycommit.updates.UpdateUiState

@Composable
internal fun UpdatesSection(
    state: UpdateUiState,
    actions: UpdateActions,
    onOpenLink: (String) -> Unit,
) {
    SettingsSection(title = "Updates") {
        SettingsGroup {
            if (state.availableVersion != null) {
                SettingsRow(
                    icon = DailyCommitIcons.Download,
                    label = "Version ${state.availableVersion} is available",
                    action = RowAction.OPEN_BROWSER,
                    // Says it aloud when the row shows up after "Check now".
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    onClick = { onOpenLink(LATEST_RELEASE_PAGE) },
                )
                SettingsDivider()
            }
            SettingsSwitchRow(
                icon = DailyCommitIcons.Refresh,
                label = "Check once a day",
                isOn = state.isAutomatic,
                onChange = actions.onSetAutomatic,
            )
            SettingsDivider()
            SettingsRow(
                icon = DailyCommitIcons.Search,
                label = "Check now",
                value = if (state.isChecking) "Checking…" else null,
                action = RowAction.RUN,
                onClick = actions.onCheckNow,
            )
        }
    }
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
        snackbarHostState.showSnackbar(message.text, duration = SnackbarDuration.Long)
        actions.onDismissMessage()
    }
}
