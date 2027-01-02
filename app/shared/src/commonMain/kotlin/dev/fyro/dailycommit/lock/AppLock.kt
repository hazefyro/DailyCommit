package dev.fyro.dailycommit.lock

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.lock_prompt
import dev.fyro.dailycommit.settings.SettingsStore
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration

/**
 * Hides the app until the system confirms the owner of the device. One instance for the whole process.
 *
 * It only covers the interface. The data on the device is not encrypted with it.
 *
 * @param hasScreenLock false when the device has nothing to confirm the owner with. The app then stays open, or a
 * setting that was restored on a new device would lock the user out.
 * @param uptime a clock that keeps running while the device sleeps, and that the user cannot change.
 */
@Stable
class AppLock(
    private val settingsStore: SettingsStore,
    val hasScreenLock: () -> Boolean,
    private val uptime: () -> Duration,
) {
    // Not a flow, so that the first frame after coming back already knows it.
    var isLocked by mutableStateOf(isNeeded())
        private set

    private var leftAt: Duration? = null

    /** What the setting becomes once the owner is confirmed. */
    private var requestedSetting: Boolean? = null

    private fun isNeeded() = settingsStore.settings.value.isAppLockOn && hasScreenLock()

    fun onLeave() {
        leftAt = uptime()
    }

    /** Call it before the app draws again. It locks an app that was left for too long, and never opens a locked one. */
    fun onReturn() {
        val away = uptime() - (leftAt ?: return)
        leftAt = null
        if (away >= settingsStore.settings.value.autoLockDelay.duration) isLocked = isNeeded()
    }

    /** Takes effect with [confirm], so that nobody else can turn the lock off. */
    fun requestSetting(isOn: Boolean) {
        requestedSetting = isOn
    }

    /** The system confirmed the owner. */
    fun confirm() {
        requestedSetting?.let(settingsStore::setAppLock)
        requestedSetting = null
        isLocked = false
    }

    /** The owner was not confirmed. */
    fun cancel() {
        requestedSetting = null
    }
}

/** What the system says when it asks for the owner. */
suspend fun appLockPrompt(): String = getString(Res.string.lock_prompt)
