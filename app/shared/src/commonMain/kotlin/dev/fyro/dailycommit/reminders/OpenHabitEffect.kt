package dev.fyro.dailycommit.reminders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlin.uuid.Uuid

/** Calls [onOpen] once for the habit of a tapped reminder. */
@Composable
internal fun OpenHabitEffect(
    habitId: Uuid?,
    onOpen: (Uuid) -> Unit,
) {
    LaunchedEffect(habitId) {
        if (habitId != null) onOpen(habitId)
    }
}
