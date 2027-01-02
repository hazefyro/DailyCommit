package dev.fyro.dailycommit

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import dev.fyro.dailycommit.reminders.rememberReminderAccess
import dev.fyro.dailycommit.text.preloadText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** What a tapped reminder or widget opens, until the app shows it. */
    private var habitToOpen by mutableStateOf<HabitLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readHabitToOpen(intent)
        val app = application as DailyCommitApplication
        // Runs next to the start of the activity, so that the first screen waits less for its text.
        app.scope.launch { preloadText() }
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName
        val releaseSource = GitHubReleaseSource()
        val ownerPrompt = DeviceOwnerPrompt(this, app.appLock)

        lifecycleScope.launch {
            app.settingsStore.settings
                .map { it.theme }
                .distinctUntilChanged()
                .collect(::applyTheme)
        }
        lifecycleScope.launch {
            app.settingsStore.settings
                .map { it.isAppLockOn }
                .distinctUntilChanged()
                .collect(::hideInRecentApps)
        }

        setContent {
            App(
                repository = app.habitRepository,
                settingsStore = app.settingsStore,
                appVersion = versionName,
                backupFilePicker = { onCreated, onOpened -> rememberBackupFilePicker(onCreated, onOpened) },
                reminderAccess = { rememberReminderAccess(app.habitReminders) },
                releaseSource = releaseSource,
                appLock = app.appLock,
                onConfirmOwner = ownerPrompt::ask,
                habitToOpen = habitToOpen,
                onHabitOpened = { habitToOpen = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readHabitToOpen(intent)
    }

    private fun readHabitToOpen(intent: Intent) {
        // The list of recent apps starts the app with the last intent again.
        val isFromRecentApps = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (!isFromRecentApps) habitToOpen = intent.habitLink ?: habitToOpen
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
