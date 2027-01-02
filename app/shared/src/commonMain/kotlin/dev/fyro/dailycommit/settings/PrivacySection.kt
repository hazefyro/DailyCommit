package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Composable
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.auto_lock_title
import dev.fyro.dailycommit.resources.settings_app_lock
import dev.fyro.dailycommit.resources.settings_privacy
import dev.fyro.dailycommit.text.asString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PrivacySection(
    uiState: SettingsUiState,
    actions: PrivacyActions,
    onScreenLockMissing: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.settings_privacy)) {
        SettingsGroup {
            SettingsSwitchRow(
                icon = DailyCommitIcons.Lock,
                label = stringResource(Res.string.settings_app_lock),
                isOn = uiState.isAppLockOn,
                onChange = { isOn ->
                    if (isOn && !actions.hasScreenLock()) onScreenLockMissing() else actions.onSetAppLock(isOn)
                },
            )
            if (uiState.isAppLockOn) {
                SettingsDivider()
                SettingsRow(
                    icon = DailyCommitIcons.Timer,
                    label = stringResource(Res.string.auto_lock_title),
                    value = uiState.autoLockDelay.label.asString(),
                    onClick = { onOpenPage(SettingsPage.AutoLock) },
                )
            }
        }
    }
}
