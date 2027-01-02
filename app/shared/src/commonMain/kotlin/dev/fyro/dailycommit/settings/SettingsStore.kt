package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.lock.AutoLockDelay
import dev.fyro.dailycommit.today.TodayLayoutMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.enums.enumEntries
import kotlin.time.Instant

enum class ThemeChoice {
    SYSTEM,
    TRUE_BLACK,
    WHITE,
}

@Immutable
data class AppSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val todayLayout: TodayLayoutMode = TodayLayoutMode.CARDS,
    val checksForUpdates: Boolean = true,
    /** When the server last answered, or null when it never did. */
    val lastUpdateCheck: Instant? = null,
    /** The latest release at that time, for example "v0.2.0". */
    val latestVersion: String? = null,
    /** Hides the app until the owner of the device is confirmed. */
    val isAppLockOn: Boolean = false,
    val autoLockDelay: AutoLockDelay = AutoLockDelay.IMMEDIATELY,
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

/** Choices, and the result of the last update check, that the app remembers between launches. */
class SettingsStore(
    private val storage: SettingsStorage = InMemorySettingsStorage(),
) {
    private val _settings =
        MutableStateFlow(
            AppSettings(
                theme = storage.readEnum(THEME_KEY) ?: ThemeChoice.SYSTEM,
                todayLayout = storage.readEnum(TODAY_LAYOUT_KEY) ?: TodayLayoutMode.CARDS,
                checksForUpdates = storage.read(CHECKS_FOR_UPDATES_KEY)?.toBooleanStrictOrNull() ?: true,
                lastUpdateCheck =
                    storage.read(LAST_UPDATE_CHECK_KEY)?.toLongOrNull()?.let(Instant::fromEpochMilliseconds),
                latestVersion = storage.read(LATEST_VERSION_KEY),
                isAppLockOn = storage.read(APP_LOCK_KEY)?.toBooleanStrictOrNull() ?: false,
                autoLockDelay = storage.readEnum(AUTO_LOCK_DELAY_KEY) ?: AutoLockDelay.IMMEDIATELY,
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

    fun setChecksForUpdates(isOn: Boolean) {
        _settings.update { it.copy(checksForUpdates = isOn) }
        storage.write(CHECKS_FOR_UPDATES_KEY, isOn.toString())
    }

    fun setAppLock(isOn: Boolean) {
        _settings.update { it.copy(isAppLockOn = isOn) }
        storage.write(APP_LOCK_KEY, isOn.toString())
    }

    fun setAutoLockDelay(delay: AutoLockDelay) {
        _settings.update { it.copy(autoLockDelay = delay) }
        storage.write(AUTO_LOCK_DELAY_KEY, delay.name)
    }

    /** Without a [latestVersion] the last known one stays. */
    fun saveUpdateCheck(
        at: Instant,
        latestVersion: String? = null,
    ) {
        _settings.update { it.copy(lastUpdateCheck = at, latestVersion = latestVersion ?: it.latestVersion) }
        storage.write(LAST_UPDATE_CHECK_KEY, at.toEpochMilliseconds().toString())
        if (latestVersion != null) storage.write(LATEST_VERSION_KEY, latestVersion)
    }

    private companion object {
        const val THEME_KEY = "theme"
        const val TODAY_LAYOUT_KEY = "today_layout"
        const val CHECKS_FOR_UPDATES_KEY = "checks_for_updates"
        const val LAST_UPDATE_CHECK_KEY = "last_update_check"
        const val LATEST_VERSION_KEY = "latest_version"
        const val APP_LOCK_KEY = "app_lock"
        const val AUTO_LOCK_DELAY_KEY = "auto_lock_delay"
    }
}

/** Null when nothing is stored or when another app version stored a value unknown to this one. */
private inline fun <reified T : Enum<T>> SettingsStorage.readEnum(key: String): T? =
    read(key)?.let { name -> enumEntries<T>().firstOrNull { it.name == name } }
