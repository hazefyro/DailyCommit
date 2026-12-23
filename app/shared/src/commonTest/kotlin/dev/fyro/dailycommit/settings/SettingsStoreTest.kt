package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.today.TodayLayoutMode
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun unknownStoredValuesFallBackToDefaults() {
        storage.write("theme", "SEPIA")
        storage.write("today_layout", "")

        assertEquals(AppSettings(), SettingsStore(storage).settings.value)
    }
}
