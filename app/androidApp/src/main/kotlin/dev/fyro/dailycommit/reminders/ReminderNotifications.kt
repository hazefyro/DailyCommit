package dev.fyro.dailycommit.reminders

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.fyro.dailycommit.HabitLink
import dev.fyro.dailycommit.R
import dev.fyro.dailycommit.isNight
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.openHabitIntent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val CHANNEL_ID = "reminders"

/** Each habit has its own notification, with the habit ID as its tag. */
private const val NOTIFICATION_ID = 1

internal class ReminderNotifications(
    private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    init {
        manager.createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.reminder_channel_name))
                .build(),
        )
    }

    val areAllowed: Boolean
        get() {
            val channel = manager.getNotificationChannelCompat(CHANNEL_ID)
            return manager.areNotificationsEnabled() && channel?.importance != NotificationManagerCompat.IMPORTANCE_NONE
        }

    fun show(
        habit: Habit,
        text: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val resources = context.resources
        val badge = habitBadge(habit, resources.configuration.isNight, resources.displayMetrics.density)
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.notification))
                .setLargeIcon(badge)
                .setContentTitle(habit.name)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(context.openHabitIntent(HabitLink(habit.id)))
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                // The text is only true today.
                .setTimeoutAfter(millisUntilMidnight())
                .build()
        manager.notify(habit.id.toString(), NOTIFICATION_ID, notification)
    }

    /** Removes the reminders of all other habits, for example after a habit was done or archived. */
    fun cancelAllExcept(habits: List<Habit>) {
        val kept = habits.map { it.id.toString() }.toSet()
        for (notification in manager.activeNotifications) {
            val habitId = notification.tag
            if (notification.id == NOTIFICATION_ID && habitId !in kept) manager.cancel(habitId, NOTIFICATION_ID)
        }
    }
}

private fun millisUntilMidnight(): Long {
    val timeZone = TimeZoneContext.System.currentTimeZone()
    val now = Clock.System.now()
    val tomorrow = now.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
    return (tomorrow.atStartOfDayIn(timeZone) - now).inWholeMilliseconds
}
