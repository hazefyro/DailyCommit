package dev.fyro.dailycommit

import android.app.Application
import dev.fyro.dailycommit.data.createHabitRepository
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.settings.SettingsStore

class DailyCommitApplication : Application() {
    /** One instance for the whole process, so recreated activities share the open database. */
    val habitRepository: HabitRepository by lazy { createHabitRepository(this) }

    val settingsStore: SettingsStore by lazy { SettingsStore(SharedPreferencesSettingsStorage(this)) }
}
