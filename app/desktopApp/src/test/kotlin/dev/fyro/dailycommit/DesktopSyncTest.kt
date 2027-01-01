package dev.fyro.dailycommit

import dev.fyro.dailycommit.data.HabitDatabase
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.settings.InMemorySettingsStorage
import dev.fyro.dailycommit.settings.SettingsStorage
import dev.fyro.dailycommit.settings.SyncState
import dev.fyro.dailycommit.settings.SyncStatus
import dev.fyro.dailycommit.sync.SyncClient
import dev.fyro.dailycommit.sync.SyncResult
import dev.fyro.dailycommit.sync.SyncServer
import dev.fyro.dailycommit.sync.createDeviceKey
import dev.fyro.dailycommit.sync.hashDeviceKey
import dev.fyro.dailycommit.sync.syncRoutes
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.nio.file.Path
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.X509TrustManager
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

private const val CERTIFICATE_FILE = "sync-certificate.p12"

class DesktopSyncTest {
    private val directory: Path = Files.createTempDirectory("dailycommit-test")
    private val otherDirectory: Path = Files.createTempDirectory("dailycommit-test")
    private val scope = CoroutineScope(SupervisorJob())
    private val storage = InMemorySettingsStorage()
    private val database = HabitDatabase(directory)
    private val deviceKey = createDeviceKey()
    private val freePort = ServerSocket(0).use { it.localPort }
    private val started = mutableListOf<DesktopSync>()

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun cleanUp() {
        started.forEach(::turnOff)
        scope.cancel()
        database.close()
        directory.deleteRecursively()
        otherDirectory.deleteRecursively()
    }

    @Test
    fun opensNoPortUntilItIsTurnedOn() {
        val sync = desktopSync()

        assertFalse(sync.state.value.isOn)
        assertFailsWith<ConnectException> { connect(freePort) }
        assertFalse(directory.resolve(CERTIFICATE_FILE).exists())

        sync.turnOn()
        connect(freePort)

        turnOff(sync)
        assertFailsWith<ConnectException> { connect(freePort) }
    }

    @Test
    fun aPairedDeviceSyncsAndItsChangesShowRightAway() =
        runBlocking {
            database.repository.saveHabit(Habit(name = "From the computer"))
            val phone = InMemoryHabitRepository(initialHabits = listOf(Habit(name = "From the phone")))
            pairDevice()
            desktopSync().turnOn()
            // What the open window watches
            val shown = scope.async { database.repository.observeHabits().first { it.size == 2 } }

            assertEquals(SyncResult.Done, phone.sync())

            val names = setOf("From the computer", "From the phone")
            assertEquals(names, withTimeout(5.seconds) { shown.await() }.map { it.name }.toSet())
            assertEquals(names, phone.getHabits().map { it.name }.toSet())
        }

    @Test
    fun rejectsAnotherKeyAndAnotherCertificate() =
        runBlocking {
            pairDevice()
            desktopSync().turnOn()
            val phone = InMemoryHabitRepository(initialHabits = listOf(Habit(name = "Secret")))

            assertEquals(SyncResult.NotPaired, phone.sync(key = createDeviceKey()))
            val otherComputer = SyncCertificate.loadOrCreate(otherDirectory).certificate
            assertFailsWith<CertificateException> { phone.sync(trusted = otherComputer) }

            assertEquals(emptyList(), database.repository.getHabits())
        }

    @Test
    fun keepsItsPortAndCertificateBetweenLaunches() =
        runBlocking {
            pairDevice()
            val port = ServerSocket(0).use { it.localPort }
            storage.write("sync_port", port.toString())
            storage.write("sync", "true")
            val phone = InMemoryHabitRepository()

            repeat(2) {
                val sync = desktopSync().also { it.await(SyncStatus.READY) }
                assertEquals(SyncResult.Done, phone.sync(port = port))
                stopServer(sync)
            }
        }

    @Test
    fun usesAnotherPortWhenItsOwnIsTaken() =
        runBlocking {
            pairDevice()
            ServerSocket(freePort).use {
                desktopSync().turnOn()

                assertNotEquals(freePort, savedPort())
                assertEquals(SyncResult.Done, InMemoryHabitRepository().sync())
            }
        }

    @Test
    fun canBeTurnedOffAndOnAgain() =
        runBlocking {
            pairDevice()
            val sync = desktopSync()
            repeat(3) {
                sync.turnOn()
                assertEquals(SyncResult.Done, InMemoryHabitRepository().sync())
                turnOff(sync)
            }
            assertEquals(freePort, savedPort())
        }

    @Test
    fun aFolderThatCannotBeUsedMakesItFail() {
        Files.createDirectory(directory.resolve(CERTIFICATE_FILE))
        val sync = desktopSync()

        sync.setOn(true)
        sync.await(SyncStatus.FAILED)
        assertFailsWith<ConnectException> { connect(freePort) }

        Files.delete(directory.resolve(CERTIFICATE_FILE))
        turnOff(sync)
        sync.turnOn()
    }

    @Test
    fun startsWithTheComputerOnlyWhileSyncIsOn() {
        val item = FakeLoginItem()
        val sync = desktopSync(item)
        sync.awaitState { it.startsWithComputer == false }

        sync.turnOn()
        assertFalse(item.hasEntry)
        sync.setStartsWithComputer(true)
        waitUntil { item.hasEntry }

        turnOff(sync)
        waitUntil { !item.hasEntry }
        sync.awaitState { it.startsWithComputer == false }
    }

    @Test
    fun removesAnEntryThatWasLeftWhenSyncWasTurnedOff() {
        val item = FakeLoginItem(hasEntry = true)

        val sync = desktopSync(item)

        waitUntil { !item.hasEntry }
        sync.awaitState { it.startsWithComputer == false }
    }

    @Test
    fun keepsTheEntryWhileSyncIsOn() {
        storage.write("sync", "true")
        val item = FakeLoginItem(hasEntry = true)

        val sync = desktopSync(item)

        sync.awaitState { it.startsWithComputer == true }
        waitUntil { item.turnedOn == 1 }
        assertTrue(item.hasEntry)
    }

    @Test
    fun anAppThatNeedsItsWindowDoesNotOfferToStartWithTheComputer() {
        val item = FakeLoginItem(hasEntry = true)
        val sync = desktopSync(item, keepsRunning = false)
        sync.turnOn()
        assertNull(sync.state.value.startsWithComputer)

        turnOff(sync)

        waitUntil { !item.hasEntry }
        assertNull(sync.state.value.startsWithComputer)
    }

    @Test
    fun aRefusedChangeOfTheStartGoesBackWithAMessage() {
        val sync = desktopSync(FakeLoginItem(isRefusing = true))
        sync.awaitState { it.startsWithComputer == false }

        sync.setStartsWithComputer(true)

        sync.awaitState { it.startsWithComputer == false && it.couldNotChangeStart }
        sync.dismissMessage()
        assertFalse(sync.state.value.couldNotChangeStart)
    }

    @Test
    fun anAppThatIsNotInstalledCannotStartWithTheComputer() {
        val sync = desktopSync(loginItem = null)
        sync.turnOn()
        sync.setStartsWithComputer(true)

        assertNull(sync.state.value.startsWithComputer)
    }

    private fun desktopSync(
        loginItem: LoginItem? = null,
        storage: SettingsStorage = this.storage,
        keepsRunning: Boolean = true,
    ) = DesktopSync(directory, storage, loginItem, keepsRunning, scope, freePort) {
        syncRoutes(database.repository, database.pairedDevices)
    }.also(started::add)

    private fun DesktopSync.turnOn() {
        setOn(true)
        await(SyncStatus.READY)
    }

    private fun turnOff(sync: DesktopSync) {
        sync.setOn(false)
        sync.await(SyncStatus.STARTING)
    }

    /** Ends the server like the end of the app does, without turning sync off. */
    private fun stopServer(sync: DesktopSync) {
        turnOff(sync)
        storage.write("sync", "true")
    }

    private fun DesktopSync.await(status: SyncStatus) = awaitState { it.status == status }

    private fun DesktopSync.awaitState(isReached: (SyncState) -> Boolean) =
        runBlocking { withTimeout(10.seconds) { state.first(isReached) } }

    private fun waitUntil(isReached: () -> Boolean) {
        repeat(500) {
            if (isReached()) return
            Thread.sleep(10)
        }
        assertTrue(isReached())
    }

    private fun savedPort() = storage.read("sync_port")!!.toInt()

    private fun connect(port: Int) = Socket(InetAddress.getLoopbackAddress(), port).close()

    private suspend fun pairDevice() =
        database.pairedDevices.addDevice(PairedDevice(Uuid.random(), hashDeviceKey(deviceKey)))

    private suspend fun InMemoryHabitRepository.sync(
        port: Int = savedPort(),
        key: String = deviceKey,
        trusted: X509Certificate = SyncCertificate.loadOrCreate(directory).certificate,
    ): SyncResult =
        HttpClient(CIO) { engine { https { trustManager = TrustOnly(trusted) } } }.use { http ->
            SyncClient(this, http).sync(SyncServer(Uuid.random(), "https://127.0.0.1:$port", key))
        }
}

/** Accepts one certificate and nothing else, like a phone does after pairing. */
private class TrustOnly(
    private val trusted: X509Certificate,
) : X509TrustManager {
    override fun checkServerTrusted(
        chain: Array<X509Certificate>,
        authType: String,
    ) {
        if (chain.first() != trusted) throw CertificateException("Another computer")
    }

    override fun checkClientTrusted(
        chain: Array<X509Certificate>,
        authType: String,
    ) = throw CertificateException()

    override fun getAcceptedIssuers() = emptyArray<X509Certificate>()
}

private class FakeLoginItem(
    private val isRefusing: Boolean = false,
    hasEntry: Boolean = false,
) : LoginItem {
    @Volatile
    var hasEntry = hasEntry
        private set

    @Volatile
    var turnedOn = 0
        private set

    override fun isOn() = hasEntry

    override fun turnOn() {
        if (isRefusing) throw IOException()
        hasEntry = true
        turnedOn++
    }

    override fun turnOff() {
        hasEntry = false
    }
}
