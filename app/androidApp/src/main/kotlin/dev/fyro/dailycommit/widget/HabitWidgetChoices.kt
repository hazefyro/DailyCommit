package dev.fyro.dailycommit.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import kotlin.uuid.Uuid

private const val FILE_NAME = "widgets"

/** Remembers which habit each widget shows. */
internal class HabitWidgetChoices(
    context: Context,
) {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    operator fun get(widgetId: Int): Uuid? = preferences.getString(widgetId.toString(), null)?.let(Uuid::parseOrNull)

    operator fun set(
        widgetId: Int,
        habitId: Uuid,
    ) = save { putString(widgetId.toString(), habitId.toString()) }

    fun remove(widgetIds: IntArray) = save { widgetIds.forEach { remove(it.toString()) } }

    /** Widgets get new IDs when the system restores them from a backup. */
    fun move(
        oldWidgetIds: IntArray,
        newWidgetIds: IntArray,
    ) {
        val habitIds = oldWidgetIds.map(::get)
        save {
            oldWidgetIds.forEach { remove(it.toString()) }
            newWidgetIds.zip(habitIds).forEach { [widgetId, habitId] ->
                if (habitId != null) putString(widgetId.toString(), habitId.toString())
            }
        }
    }

    /** Waits for the file, because the process of a widget can end right after it. */
    @SuppressLint("ApplySharedPref", "UseKtx") // The extension for this does not wait by default.
    private fun save(change: SharedPreferences.Editor.() -> Unit) {
        preferences.edit().apply(change).commit()
    }
}
