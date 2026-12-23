package dev.fyro.dailycommit

import android.content.Context
import dev.fyro.dailycommit.settings.SettingsStorage

private const val FILE_NAME = "settings"

class SharedPreferencesSettingsStorage(
    context: Context,
) : SettingsStorage {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): String? = preferences.getString(key, null)

    override fun write(
        key: String,
        value: String,
    ) {
        preferences.edit().putString(key, value).apply()
    }
}
