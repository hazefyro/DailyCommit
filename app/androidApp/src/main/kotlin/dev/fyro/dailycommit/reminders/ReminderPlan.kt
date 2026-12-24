package dev.fyro.dailycommit.reminders

import android.content.Context
import androidx.core.content.edit
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val FILE_NAME = "reminders"

/** Remembers the next reminder of each habit, so that one missed while the phone was off can still be shown. */
internal class ReminderPlan(
    context: Context,
) {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun read(): Map<Uuid, Instant> =
        buildMap {
            for ([key, value] in preferences.all) {
                val habitId = Uuid.parseOrNull(key)
                if (habitId != null && value is Long) put(habitId, Instant.fromEpochMilliseconds(value))
            }
        }

    /** Waits for the file, because the process of an alarm can end right after it. */
    fun write(reminders: Map<Uuid, Instant>) {
        if (reminders == read()) return
        preferences.edit(commit = true) {
            clear()
            for ([habitId, time] in reminders) {
                putLong(habitId.toString(), time.toEpochMilliseconds())
            }
        }
    }
}
