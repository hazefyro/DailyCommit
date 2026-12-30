package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

enum class SyncStatus {
    STARTING,
    READY,
    FAILED,
}

@Immutable
data class SyncState(
    val isOn: Boolean = false,
    /** Says something only while sync is on. */
    val status: SyncStatus = SyncStatus.STARTING,
    /** Null when the app cannot start with the computer, for example because it is not installed. */
    val startsWithComputer: Boolean? = null,
    /** True when the app stays open without a window while sync is on. */
    val keepsRunning: Boolean = true,
    /** The last change of [startsWithComputer] did not work. */
    val couldNotChangeStart: Boolean = false,
)

/** Lets other devices sync with this one. Only the desktop app can do that. */
interface SyncControl {
    val state: StateFlow<SyncState>

    fun setOn(isOn: Boolean)

    fun setStartsWithComputer(isOn: Boolean)

    fun dismissMessage()
}
