package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.lock.AppLock
import dev.fyro.dailycommit.lock.AutoLockDelay

/** What the Privacy section of settings can do. */
class PrivacyActions(
    /** False when the device has nothing to lock the app with. */
    val hasScreenLock: () -> Boolean,
    /** Asks for the owner of the device first. */
    val onSetAppLock: (Boolean) -> Unit,
    val onSelectAutoLockDelay: (AutoLockDelay) -> Unit,
)

internal fun privacyActionsOf(
    appLock: AppLock?,
    viewModel: SettingsViewModel,
    onConfirmOwner: () -> Unit,
): PrivacyActions? {
    if (appLock == null) return null
    return PrivacyActions(
        hasScreenLock = appLock.hasScreenLock,
        onSetAppLock = { isOn ->
            appLock.requestSetting(isOn)
            onConfirmOwner()
        },
        onSelectAutoLockDelay = viewModel::setAutoLockDelay,
    )
}
