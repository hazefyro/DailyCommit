package dev.fyro.dailycommit

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import dev.fyro.dailycommit.settings.ThemeChoice
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DailyCommitApplication
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName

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
            )
        }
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
            // Android 9 and older use these colors. Android 7 always has light icons, so it always uses black.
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
