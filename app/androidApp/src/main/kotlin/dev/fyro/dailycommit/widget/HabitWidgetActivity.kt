package dev.fyro.dailycommit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import dev.fyro.dailycommit.DailyCommitApplication
import dev.fyro.dailycommit.DeviceOwnerPrompt
import dev.fyro.dailycommit.MainActivity
import dev.fyro.dailycommit.applyTheme
import kotlinx.coroutines.launch

/** Asks for the habit of a widget, when it is added or changed later. */
class HabitWidgetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DailyCommitApplication
        val widgetId =
            intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        // Leaving without a choice does not add the widget.
        setResult(RESULT_CANCELED, result)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()

        val ownerPrompt = DeviceOwnerPrompt(this, app.appLock)
        applyTheme(app.settingsStore.settings.value.theme)
        setContent {
            WidgetHabitPicker(
                repository = app.habitRepository,
                settingsStore = app.settingsStore,
                appLock = app.appLock,
                onConfirmOwner = ownerPrompt::ask,
                selectedHabitId = app.habitWidgets.habitOf(widgetId),
                onSelect = { habitId ->
                    lifecycleScope.launch {
                        app.habitWidgets.choose(widgetId, habitId)
                        setResult(RESULT_OK, result)
                        finish()
                    }
                },
                onOpenApp = {
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    finish()
                },
            )
        }
    }
}

internal fun Context.chooseHabitIntent(widgetId: Int): PendingIntent =
    PendingIntent.getActivity(
        this,
        widgetId,
        Intent(this, HabitWidgetActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            .setData("widget:$widgetId".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
