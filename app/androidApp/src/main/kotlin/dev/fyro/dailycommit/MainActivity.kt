package dev.fyro.dailycommit

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import dev.fyro.dailycommit.reminders.rememberReminderAccess
import dev.fyro.dailycommit.reminders.reminderHabitId
import dev.fyro.dailycommit.settings.ThemeChoice
import dev.fyro.dailycommit.text.preloadText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

class MainActivity : ComponentActivity() {
    /** The habit of a tapped reminder, until the app shows it. */
    private var habitToOpen by mutableStateOf<Uuid?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readHabitToOpen(intent)
        val app = application as DailyCommitApplication
        // Runs next to the start of the activity, so that the first screen waits less for its text.
        app.scope.launch { preloadText() }
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName
        val releaseSource = GitHubReleaseSource()

        lifecycleScope.launch {
            app.settingsStore.settings
                .map { it.theme }
                .distinctUntilChanged()
                .collect(::applyTheme)
        }

        setContent {
            App(
                repository = app.habitRepository,
                settingsStore = app.settingsStore,
                appVersion = versionName,
                backupFilePicker = { onCreated, onOpened -> rememberBackupFilePicker(onCreated, onOpened) },
                reminderAccess = { rememberReminderAccess(app.habitReminders) },
                releaseSource = releaseSource,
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
        if (!isFromRecentApps) habitToOpen = intent.reminderHabitId ?: habitToOpen
    }

    /** Colors what the system draws: the bar icons, and the window before the first Compose frame. */
    private fun applyTheme(theme: ThemeChoice) {
        val isDark =
            when (theme) {
                ThemeChoice.SYSTEM -> resources.configuration.isNight
                ThemeChoice.TRUE_BLACK -> true
                ThemeChoice.WHITE -> false
            }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
            // Android 9 and older use these colors.
            navigationBarStyle = SystemBarStyle.auto(Color.WHITE, Color.BLACK) { isDark },
        )
        window.setBackgroundDrawableResource(
            when (theme) {
                ThemeChoice.SYSTEM -> R.color.window_background
                ThemeChoice.TRUE_BLACK -> R.color.true_black
                ThemeChoice.WHITE -> R.color.white
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setSplashScreenTheme(
                when (theme) {
                    ThemeChoice.SYSTEM -> R.style.Theme_DailyCommit
                    ThemeChoice.TRUE_BLACK -> R.style.Theme_DailyCommit_TrueBlack
                    ThemeChoice.WHITE -> R.style.Theme_DailyCommit_White
                },
            )
        }
    }
}

private val Configuration.isNight: Boolean
    get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
