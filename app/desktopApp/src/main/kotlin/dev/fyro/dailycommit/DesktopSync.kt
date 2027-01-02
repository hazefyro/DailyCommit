package dev.fyro.dailycommit

import dev.fyro.dailycommit.settings.SettingsStorage
import dev.fyro.dailycommit.settings.SyncControl
import dev.fyro.dailycommit.settings.SyncState
import dev.fyro.dailycommit.settings.SyncStatus
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.applicationEnvironment
import io.ktor.server.engine.embeddedServer
import io.ktor.server.engine.sslConnector
import io.ktor.server.netty.Netty
import io.ktor.server.netty.NettyApplicationEngine
import io.ktor.server.routing.Route
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.nio.file.Path
import java.security.GeneralSecurityException

private const val SYNC_KEY = "sync"
private const val PORT_KEY = "sync_port"

/** Not from the range that systems give to outgoing connections, so it is rarely taken. */
private const val DEFAULT_PORT = 28_373
private const val ANY_FREE_PORT = 0
private const val STOP_TIMEOUT_MILLIS = 1_000L

/**
 * Runs the sync server while sync is on, and remembers that choice.
 *
 * @param loginItem starts the app with the computer, or null when it cannot.
 * @param keepsRunning whether the app stays open without a window.
 * @param routes what the server answers.
 */
internal class DesktopSync(
    private val directory: Path,
    private val storage: SettingsStorage,
    private val loginItem: LoginItem?,
    keepsRunning: Boolean,
    private val scope: CoroutineScope,
    private val defaultPort: Int = DEFAULT_PORT,
    private val routes: Route.() -> Unit,
) : SyncControl {
    private val _state =
        MutableStateFlow(
            SyncState(isOn = storage.read(SYNC_KEY).toBoolean(), keepsRunning = keepsRunning),
        )
    override val state: StateFlow<SyncState> = _state.asStateFlow()

    /** Changes of the [loginItem] have to happen in the order in which the user made them. */
    private val oneAtATime = Dispatchers.IO.limitedParallelism(1)

    private var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null

    init {
        scope.launch(Dispatchers.IO) {
            state.map { it.isOn }.distinctUntilChanged().collect { isOn -> if (isOn) start() else stop() }
        }
        if (loginItem != null) scope.launch(oneAtATime) { readLoginItem(loginItem) }
    }

    override fun setOn(isOn: Boolean) {
        _state.update { it.copy(isOn = isOn) }
        storage.write(SYNC_KEY, isOn.toString())
        // Without sync, starting with the computer would only open a window that nobody asked for.
        if (!isOn) setStartsWithComputer(false)
    }

    override fun setStartsWithComputer(isOn: Boolean) {
        if (loginItem == null) return
        _state.update { it.withStart(isOn).copy(couldNotChangeStart = false) }
        scope.launch(oneAtATime) {
            try {
                if (isOn) loginItem.turnOn() else loginItem.turnOff()
                _state.update { it.withStart(isOn) }
            } catch (_: IOException) {
                _state.update { it.withStart(!isOn).copy(couldNotChangeStart = true) }
            }
        }
    }

    override fun dismissMessage() = _state.update { it.copy(couldNotChangeStart = false) }

    private fun readLoginItem(item: LoginItem) {
        val hasEntry = item.isOn()
        // Removing the entry may have failed when sync was turned off.
        val isOn = hasEntry && state.value.isOn
        _state.update { it.withStart(isOn) }
        if (!hasEntry) return
        try {
            // The app may have been moved since then.
            if (isOn) item.turnOn() else item.turnOff()
        } catch (_: IOException) {
            // It stays as it was, and the next start tries again.
        }
    }

    /** An app that needs its window would open it at every login, so it does not offer to start with the computer. */
    private fun SyncState.withStart(isOn: Boolean) = copy(startsWithComputer = isOn.takeIf { keepsRunning })

    private fun start() {
        val status =
            try {
                server = startOnFreePort(SyncCertificate.loadOrCreate(directory))
                SyncStatus.READY
            } catch (_: IOException) {
                SyncStatus.FAILED
            } catch (_: GeneralSecurityException) {
                SyncStatus.FAILED
            }
        _state.update { it.copy(status = status) }
    }

    private fun stop() {
        server?.stop(gracePeriodMillis = 0, timeoutMillis = STOP_TIMEOUT_MILLIS)
        server = null
        _state.update { it.copy(status = SyncStatus.STARTING) }
    }

    /** Other devices remember the port, so it changes only when another app took it. */
    private fun startOnFreePort(certificate: SyncCertificate) =
        try {
            startServer(certificate, storage.read(PORT_KEY)?.toIntOrNull()?.takeIf { it in 1..65_535 } ?: defaultPort)
        } catch (_: IOException) {
            startServer(certificate, ANY_FREE_PORT)
        }

    private fun startServer(
        certificate: SyncCertificate,
        port: Int,
    ): EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration> {
        val server =
            embeddedServer(
                factory = Netty,
                environment = applicationEnvironment(),
                configure = {
                    // One phone at a time needs no more.
                    connectionGroupSize = 1
                    workerGroupSize = 2
                    callGroupSize = 2
                    shutdownGracePeriod = 0
                    shutdownTimeout = STOP_TIMEOUT_MILLIS
                    sslConnector(
                        keyStore = certificate.keyStore,
                        keyAlias = certificate.alias,
                        keyStorePassword = { certificate.password },
                        privateKeyPassword = { certificate.password },
                    ) {
                        this.port = port
                    }
                },
            ) { routing(routes) }
        server.start()
        val usedPort = runBlocking { server.engine.resolvedConnectors() }.single().port
        storage.write(PORT_KEY, usedPort.toString())
        return server
    }
}
