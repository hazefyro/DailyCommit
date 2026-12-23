package dev.fyro.dailycommit

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as DailyCommitApplication
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName

        lifecycleScope.launch {
            app.settingsStore.settings
                .map { it.theme }
                .distinctUntilChanged()
                .collect(::applyLaunchTheme)
        }

        setContent {
            App(
                repository = app.habitRepository,
                settingsStore = app.settingsStore,
                appVersion = versionName,
            )
        }
    }

    /** Colors what the system draws before the first Compose frame, now and on the next launch. */
    private fun applyLaunchTheme(theme: ThemeChoice) {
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

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
