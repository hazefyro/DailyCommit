package dev.fyro.dailycommit.updates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Checks for a new version whenever the app opens. Without a view model there is never one. */
@Composable
internal fun UpdateViewModel?.checkAndCollectState(): State<UpdateUiState> {
    if (this == null) return remember { mutableStateOf(UpdateUiState()) }
    if (!LocalInspectionMode.current) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { checkIfDue() }
    }
    return uiState.collectAsState()
}
