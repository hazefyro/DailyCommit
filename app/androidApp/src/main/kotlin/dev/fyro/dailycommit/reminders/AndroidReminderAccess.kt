package dev.fyro.dailycommit.reminders

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
fun rememberReminderAccess(reminders: HabitReminders): ReminderAccess {
    val context = LocalContext.current
    var areAllowed by remember { mutableStateOf(reminders.areAllowed) }
    // Keeps the form from saying that notifications are off while the question is on the screen.
    var isAsking by remember { mutableStateOf(false) }
    val permissionLauncher =
        rememberLauncherForActivityResult(RequestPermission()) {
            isAsking = false
            areAllowed = reminders.areAllowed
        }

    // The user may come back from the system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { areAllowed = reminders.areAllowed }

    return ReminderAccess(
        is24Hour = DateFormat.is24HourFormat(context),
        isBlocked = !areAllowed && !isAsking,
        onRequestPermission = {
            // Older versions of Android show notifications without asking.
            if (!areAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                isAsking = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenSettings = { context.startActivity(notificationSettingsIntent(context)) },
    )
}

private fun notificationSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
