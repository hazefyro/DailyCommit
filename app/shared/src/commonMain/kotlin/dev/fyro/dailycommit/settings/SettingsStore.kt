package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.today.TodayLayoutMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.enums.enumEntries

enum class ThemeChoice {
    SYSTEM,
    TRUE_BLACK,
    WHITE,
}

@Immutable
data class AppSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val todayLayout: TodayLayoutMode = TodayLayoutMode.CARDS,
)

/** Small key-value storage. Reads must be fast, because the first frame waits for them. */
interface SettingsStorage {
    fun read(key: String): String?

    fun write(
        key: String,
        value: String,
    )
}

/** Forgets everything when the app closes. */
class InMemorySettingsStorage : SettingsStorage {
    private val values = mutableMapOf<String, String>()

    override fun read(key: String): String? = values[key]

    override fun write(
        key: String,
        value: String,
    ) {
        values[key] = value
    }
}

/** Choices that the app remembers between launches. */
class SettingsStore(
    private val storage: SettingsStorage = InMemorySettingsStorage(),
) {
    private val _settings =
        MutableStateFlow(
            AppSettings(
                theme = storage.readEnum(THEME_KEY) ?: ThemeChoice.SYSTEM,
                todayLayout = storage.readEnum(TODAY_LAYOUT_KEY) ?: TodayLayoutMode.CARDS,
            ),
        )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setTheme(theme: ThemeChoice) {
        _settings.update { it.copy(theme = theme) }
        storage.write(THEME_KEY, theme.name)
    }

    fun setTodayLayout(layout: TodayLayoutMode) {
        _settings.update { it.copy(todayLayout = layout) }
        storage.write(TODAY_LAYOUT_KEY, layout.name)
    }

    private companion object {
        const val THEME_KEY = "theme"
        const val TODAY_LAYOUT_KEY = "today_layout"
    }
}

/** Null when nothing is stored or when another app version stored a value unknown to this one. */
private inline fun <reified T : Enum<T>> SettingsStorage.readEnum(key: String): T? =
    read(key)?.let { name -> enumEntries<T>().firstOrNull { it.name == name } }
