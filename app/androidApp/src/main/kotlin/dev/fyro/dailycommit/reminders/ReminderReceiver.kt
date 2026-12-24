package dev.fyro.dailycommit.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.fyro.dailycommit.DailyCommitApplication
import kotlinx.coroutines.launch

/** Runs on an alarm, and after a restart, an app update or a change of the clock or the time zone. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val app = context.applicationContext as DailyCommitApplication
        val result = goAsync()
        app.scope.launch {
            try {
                app.habitReminders.update()
            } finally {
                result.finish()
            }
        }
    }
}
