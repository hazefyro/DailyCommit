package dev.fyro.dailycommit

import android.app.Application
import dev.fyro.dailycommit.data.createHabitRepository
import dev.fyro.dailycommit.reminders.HabitReminders
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyCommitApplication : Application() {
    /** Work that outlives activities and receivers. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** One instance for the whole process, so recreated activities share the open database. */
    val habitRepository: HabitRepository by lazy { createHabitRepository(this) }

    val settingsStore: SettingsStore by lazy { SettingsStore(SharedPreferencesSettingsStorage(this)) }

    val habitReminders: HabitReminders by lazy { HabitReminders(this, habitRepository) }

    override fun onCreate() {
        super.onCreate()
        scope.launch { habitReminders.followChanges() }
    }
}
