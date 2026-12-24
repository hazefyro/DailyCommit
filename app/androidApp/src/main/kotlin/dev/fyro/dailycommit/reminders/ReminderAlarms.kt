package dev.fyro.dailycommit.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val ACTION_ON_TIME = "dev.fyro.dailycommit.REMINDER"
private const val ACTION_WHILE_IDLE = "dev.fyro.dailycommit.REMINDER_WHILE_IDLE"

/** The shortest window that Android 12 and newer accept. */
private val WINDOW = 10.minutes

/** One alarm for the next reminder of all habits. It is not exact, so it needs no permission. */
internal class ReminderAlarms(
    private val context: Context,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * Sets two alarms for [time], or none. The first comes within [WINDOW], but waits while the phone sleeps in
     * Doze. The second comes in Doze too, but up to an hour late. Whichever is later finds nothing left to show.
     */
    fun setFor(time: Instant?) {
        val onTime = alarmIntent(ACTION_ON_TIME)
        val whileIdle = alarmIntent(ACTION_WHILE_IDLE)
        if (time == null) {
            alarmManager.cancel(onTime)
            alarmManager.cancel(whileIdle)
        } else {
            val timeMillis = time.toEpochMilliseconds()
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, timeMillis, WINDOW.inWholeMilliseconds, onTime)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, whileIdle)
        }
    }

    private fun alarmIntent(action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
