package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.lock.AutoLockDelay
import dev.fyro.dailycommit.today.TodayLayoutMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SettingsStoreTest {
    private val storage = InMemorySettingsStorage()

    @Test
    fun startsWithDefaults() {
        assertEquals(AppSettings(ThemeChoice.SYSTEM, TodayLayoutMode.CARDS), SettingsStore(storage).settings.value)
    }

    @Test
    fun choicesSurviveARestart() {
        for (theme in ThemeChoice.entries) {
            for (layout in TodayLayoutMode.entries) {
                val store = SettingsStore(storage)
                store.setTheme(theme)
                store.setTodayLayout(layout)

                assertEquals(AppSettings(theme, layout), store.settings.value)
                assertEquals(AppSettings(theme, layout), SettingsStore(storage).settings.value)
            }
        }
    }

    @Test
    fun updateChecksSurviveARestart() {
        val first = Instant.parse("2026-12-23T12:00:00Z")
        val second = Instant.parse("2026-12-24T12:00:00Z")
        val store = SettingsStore(storage)
        store.setChecksForUpdates(false)
        store.saveUpdateCheck(first, "v0.2.0")
        store.saveUpdateCheck(second)

        val expected = AppSettings(checksForUpdates = false, lastUpdateCheck = second, latestVersion = "v0.2.0")
        assertEquals(expected, store.settings.value)
        assertEquals(expected, SettingsStore(storage).settings.value)
    }

    @Test
    fun theAppLockSurvivesARestart() {
        for (delay in AutoLockDelay.entries) {
            val store = SettingsStore(storage)
            store.setAppLock(true)
            store.setAutoLockDelay(delay)

            val expected = AppSettings(isAppLockOn = true, autoLockDelay = delay)
            assertEquals(expected, store.settings.value)
            assertEquals(expected, SettingsStore(storage).settings.value)
        }
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() {
        storage.write("checks_for_updates", "maybe")
        storage.write("last_update_check", "yesterday")
        storage.write("theme", "SEPIA")
        storage.write("app_lock", "maybe")
        storage.write("auto_lock_delay", "NEVER")
        storage.write("today_layout", "")

        assertEquals(AppSettings(), SettingsStore(storage).settings.value)
    }
}
