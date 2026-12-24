package dev.fyro.dailycommit.reminders

import android.annotation.SuppressLint
import android.content.Context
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

    /** False after a failed write, when [read] already returns the new plan although the file does not have it. */
    private var isSaved = true

    /** Waits for the file, because the process of an alarm can end right after it. */
    @SuppressLint("ApplySharedPref", "UseKtx") // The extension for this hides whether the file was written.
    fun write(reminders: Map<Uuid, Instant>) {
        if (isSaved && reminders == read()) return
        val editor = preferences.edit().clear()
        for ([habitId, time] in reminders) {
            editor.putLong(habitId.toString(), time.toEpochMilliseconds())
        }
        isSaved = editor.commit()
    }
}
