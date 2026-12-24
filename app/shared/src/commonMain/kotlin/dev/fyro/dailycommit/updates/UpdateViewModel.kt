package dev.fyro.dailycommit.updates

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.settings.AppSettings
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

private val CHECK_INTERVAL = 1.days

/** Tells how a check that the user asked for went. A new version shows up as a row instead. */
enum class UpdateMessage(
    val text: String,
) {
    UP_TO_DATE("You have the latest version."),
    FAILED("Could not check for a new version. Try again later."),
}

@Immutable
data class UpdateUiState(
    /** For example "0.2.0", or null when there is nothing newer. */
    val availableVersion: String? = null,
    val isAutomatic: Boolean = true,
    val isChecking: Boolean = false,
    val message: UpdateMessage? = null,
)

/** Finds out about new versions: once a day when the app opens, and whenever the user asks. */
class UpdateViewModel(
    private val currentVersion: String,
    private val source: ReleaseSource,
    private val store: SettingsStore,
    private val clock: Clock = Clock.System,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private data class Check(
        val isRunning: Boolean = false,
        /** The user waits for the result, so a failure is not silent. */
        val isRequested: Boolean = false,
        val message: UpdateMessage? = null,
    )

    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val check = MutableStateFlow(Check())

    val uiState: StateFlow<UpdateUiState> =
        combine(store.settings, check, ::toUiState)
            .stateIn(
                scope = actionScope,
                started = SharingStarted.Eagerly,
                initialValue = toUiState(store.settings.value, check.value),
            )

    /** Call when the app opens. Stays silent when something fails. */
    fun checkIfDue() {
        val settings = store.settings.value
        if (!settings.checksForUpdates || check.value.isRunning) return
        val sinceLastCheck = settings.lastUpdateCheck?.let { clock.now() - it }
        // A negative time means that the clock was set back.
        if (sinceLastCheck != null && sinceLastCheck in Duration.ZERO..<CHECK_INTERVAL) return
        start(isRequested = false)
    }

    fun checkNow() {
        if (check.value.isRunning) {
            check.update { it.copy(isRequested = true, message = null) }
        } else {
            start(isRequested = true)
        }
    }

    fun setAutomatic(isAutomatic: Boolean) {
        store.setChecksForUpdates(isAutomatic)
        checkIfDue()
    }

    fun dismissMessage() {
        check.update { it.copy(message = null) }
    }

    private fun start(isRequested: Boolean) {
        check.value = Check(isRunning = true, isRequested = isRequested)
        actionScope.launch {
            val answer = source.latestRelease()
            when (answer) {
                is ReleaseAnswer.Latest -> store.saveUpdateCheck(clock.now(), answer.version)

                ReleaseAnswer.Refused -> store.saveUpdateCheck(clock.now())

                // Not saved, so that the app asks again when it opens with a network.
                ReleaseAnswer.Unreachable -> Unit
            }
            check.update { Check(message = if (it.isRequested) messageFor(answer) else null) }
        }
    }

    private fun messageFor(answer: ReleaseAnswer): UpdateMessage? =
        when {
            answer !is ReleaseAnswer.Latest -> UpdateMessage.FAILED
            isNewerVersion(answer.version, currentVersion) -> null
            else -> UpdateMessage.UP_TO_DATE
        }

    private fun toUiState(
        settings: AppSettings,
        check: Check,
    ) = UpdateUiState(
        availableVersion =
            settings.latestVersion
                ?.takeIf { isNewerVersion(it, currentVersion) }
                ?.removePrefix("v"),
        isAutomatic = settings.checksForUpdates,
        isChecking = check.isRunning,
        message = check.message,
    )
}
