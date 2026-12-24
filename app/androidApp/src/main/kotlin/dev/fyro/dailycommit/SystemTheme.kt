package dev.fyro.dailycommit

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import dev.fyro.dailycommit.settings.ThemeChoice

internal val Configuration.isNight: Boolean
    get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** Colors what the system draws: the bar icons, and the window before the first Compose frame. */
internal fun ComponentActivity.applyTheme(theme: ThemeChoice) {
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
