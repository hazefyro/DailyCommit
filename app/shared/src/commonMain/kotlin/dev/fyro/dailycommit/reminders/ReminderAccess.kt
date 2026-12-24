package dev.fyro.dailycommit.reminders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/** What the habit form needs to offer reminders. */
@Immutable
class ReminderAccess(
    val is24Hour: Boolean,
    /** True when the system would not show a reminder. */
    val isBlocked: Boolean,
    /** Asks for the permission to show notifications, unless the user already gave it. */
    val onRequestPermission: () -> Unit,
    /** Opens the notification settings of the app. */
    val onOpenSettings: () -> Unit,
)

/** Creates the access of a platform and keeps it up to date. */
typealias ReminderAccessFactory = @Composable () -> ReminderAccess
