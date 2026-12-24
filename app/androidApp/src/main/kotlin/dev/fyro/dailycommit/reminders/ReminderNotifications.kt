package dev.fyro.dailycommit.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dev.fyro.dailycommit.MainActivity
import dev.fyro.dailycommit.R
import dev.fyro.dailycommit.model.Habit
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val CHANNEL_ID = "reminders"
private const val HABIT_URI = "dailycommit://habit/"

/** Each habit has its own notification, with the habit ID as its tag. */
private const val NOTIFICATION_ID = 1

/** The habit of a tapped reminder. */
internal val Intent.reminderHabitId: Uuid?
    get() = dataString?.takeIf { it.startsWith(HABIT_URI) }?.let { Uuid.parseOrNull(it.removePrefix(HABIT_URI)) }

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
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.notification))
                .setLargeIcon(habitBadge(habit, context.isNight, context.resources.displayMetrics.density))
                .setContentTitle(habit.name)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(openHabitIntent(habit))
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

    private fun openHabitIntent(habit: Habit): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            // The data makes the intent of each habit different.
            Intent(context, MainActivity::class.java)
                .setData((HABIT_URI + habit.id).toUri())
                .setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

private fun millisUntilMidnight(): Long {
    val timeZone = TimeZoneContext.System.currentTimeZone()
    val now = Clock.System.now()
    val tomorrow = now.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
    return (tomorrow.atStartOfDayIn(timeZone) - now).inWholeMilliseconds
}

private val Context.isNight: Boolean
    get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
