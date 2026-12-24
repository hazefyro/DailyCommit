package dev.fyro.dailycommit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri
import dev.fyro.dailycommit.DailyCommitApplication
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

private const val ACTION_SAVE_ENTRY = "dev.fyro.dailycommit.WIDGET_SAVE_ENTRY"
private const val ACTION_RESTORE = "dev.fyro.dailycommit.WIDGET_RESTORE"
private const val ACTION_NEW_DAY = "dev.fyro.dailycommit.WIDGET_NEW_DAY"
private const val HABIT_ID_SCHEME = "habit"

private val Context.app: DailyCommitApplication
    get() = applicationContext as DailyCommitApplication

/** A widget with one habit. Runs when the system or a tap asks for something, see [HabitWidgets] for the rest. */
class HabitWidgetProvider : AppWidgetProvider() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val habitId = intent.data?.schemeSpecificPart?.let(Uuid::parseOrNull)
        when (intent.action) {
            ACTION_SAVE_ENTRY -> {
                runAndUpdate(context) { if (habitId != null) it.saveEntry(habitId) }
            }

            ACTION_RESTORE -> {
                runAndUpdate(context) { if (habitId != null) it.restore(habitId) }
            }

            ACTION_NEW_DAY,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            -> {
                runAndUpdate(context)
            }

            else -> {
                super.onReceive(context, intent)
            }
        }
    }

    /** Also after a restart of the phone and an update of the app, which both drop the alarm for the next day. */
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
    ) = runAndUpdate(context, redraw = true)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        options: Bundle,
    ) = runAndUpdate(context)

    override fun onDeleted(
        context: Context,
        widgetIds: IntArray,
    ) = runAndUpdate(context) { it.forget(widgetIds) }

    /** The system calls [onUpdate] right after this. */
    override fun onRestored(
        context: Context,
        oldWidgetIds: IntArray,
        newWidgetIds: IntArray,
    ) = context.app.habitWidgets.move(oldWidgetIds, newWidgetIds)

    private fun runAndUpdate(
        context: Context,
        redraw: Boolean = false,
        action: suspend (HabitWidgets) -> Unit = {},
    ) {
        val app = context.app
        val result = goAsync()
        app.scope.launch {
            try {
                // Created here, because opening the database takes too long for the main thread.
                val widgets = app.habitWidgets
                action(widgets)
                widgets.update(redraw)
            } finally {
                result.finish()
            }
        }
    }
}

internal fun Context.saveEntryIntent(habitId: Uuid): PendingIntent = widgetIntent(ACTION_SAVE_ENTRY, habitId)

internal fun Context.restoreHabitIntent(habitId: Uuid): PendingIntent = widgetIntent(ACTION_RESTORE, habitId)

internal fun Context.newDayIntent(): PendingIntent = widgetIntent(ACTION_NEW_DAY, habitId = null)

private fun Context.widgetIntent(
    action: String,
    habitId: Uuid?,
): PendingIntent =
    PendingIntent.getBroadcast(
        this,
        0,
        Intent(this, HabitWidgetProvider::class.java)
            .setAction(action)
            // The data makes the intent of each habit different.
            .setData(habitId?.let { "$HABIT_ID_SCHEME:$it".toUri() })
            // Someone waits for the answer to a tap.
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
