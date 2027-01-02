package dev.fyro.dailycommit

import android.app.Application
import android.content.res.Configuration
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dev.fyro.dailycommit.data.createHabitRepository
import dev.fyro.dailycommit.lock.AppLock
import dev.fyro.dailycommit.reminders.HabitReminders
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.settings.SettingsStore
import dev.fyro.dailycommit.widget.HabitWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val WIDGETS_DELAY = 2.seconds

class DailyCommitApplication : Application() {
    /** Work that outlives activities and receivers. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** One instance for the whole process, so recreated activities share the open database. */
    val habitRepository: HabitRepository by lazy { createHabitRepository(this) }

    val settingsStore: SettingsStore by lazy { SettingsStore(SharedPreferencesSettingsStorage(this)) }

    val appLock: AppLock by lazy {
        AppLock(
            settingsStore = settingsStore,
            hasScreenLock = { keyguard.isDeviceSecure },
            uptime = { SystemClock.elapsedRealtime().milliseconds },
        )
    }

    val habitReminders: HabitReminders by lazy { HabitReminders(this, habitRepository) }

    val habitWidgets: HabitWidgets by lazy { HabitWidgets(this, habitRepository, settingsStore) }

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                // Not when the screen turns or one activity opens another.
                override fun onStop(owner: LifecycleOwner) = appLock.onLeave()

                override fun onStart(owner: LifecycleOwner) = appLock.onReturn()
            },
        )
        scope.launch { habitReminders.followChanges() }
        scope.launch {
            // The widgets already show the latest change, so they can wait until the app has started.
            delay(WIDGETS_DELAY)
            habitWidgets.followChanges()
        }
    }

    /** The size of text or the theme of the system. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scope.launch { habitWidgets.update() }
    }
}
