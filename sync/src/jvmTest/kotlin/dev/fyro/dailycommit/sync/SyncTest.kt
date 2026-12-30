package dev.fyro.dailycommit.sync

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.data.HabitDatabase
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.repository.PairedDeviceRepository
import dev.fyro.dailycommit.repository.SyncProgress
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.server.application.Application
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyTo
import kotlin.io.path.createDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Syncs databases in real files through a real server on this computer. */
class SyncTest {
    private val directory = Files.createTempDirectory("dailycommit-sync-test")
    private val today = LocalDate(2026, 12, 21)
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00Z")
    private val meditate = Habit(name = "Meditate", createdAt = t1)
    private val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), createdAt = t2)

    private val servers = mutableListOf<EmbeddedServer<*, *>>()
    private val databases = mutableListOf<HabitDatabase>()

    private var requests = 0
    private var largestRequest = 0
    private var loseAnswer: (request: Int) -> Boolean = { false }

    /** Counts the requests and can lose an answer after the server has done its part. */
    private val connection =
        createClientPlugin("Connection") {
            on(Send) { request ->
                largestRequest = maxOf(largestRequest, (request.body as TextContent).text.length)
                val answer = proceed(request)
                requests++
                if (loseAnswer(requests)) throw IOException("The answer was lost") else answer
            }
        }
    private val http = HttpClient(CIO) { install(connection) }

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun stop() {
        http.close()
        servers.forEach { it.stop(gracePeriodMillis = 0, timeoutMillis = 0) }
        databases.forEach(HabitDatabase::close)
        directory.deleteRecursively()
    }

    @Test
    fun theFirstSyncMergesBothSides() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            computer.repository.saveHabit(water)
            computer.repository.recordCompletion(water.id, today, at = t2)
            phone.repository.saveHabit(meditate)
            phone.repository.toggleBooleanCompletion(meditate.id, today, at = t1)

            assertEquals(SyncResult.Done, phone.sync())

            val merged = phone.repository.exportData()
            assertEquals(setOf(meditate, water), merged.habits.toSet())
            assertEquals(2, merged.completions.size)
            assertSameData(phone, computer)
        }

    @Test
    fun laterSyncsMergeChangesOfBothSides() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.repository.saveHabit(water)
            phone.repository.recordCompletion(water.id, today, at = t1)
            phone.sync()

            phone.repository.replaceDay(water.id, today, total = Fixed.of(3), at = t1 + 5.minutes)
            computer.repository.replaceDay(water.id, today, total = Fixed.of(5), at = t1 + 9.minutes)
            computer.repository.saveHabit(water.edit(name = "Tea", at = t2))
            phone.repository.saveHabit(meditate)
            phone.repository.deleteHabit(meditate.id, at = t2)

            assertEquals(SyncResult.Done, phone.sync())

            assertSameData(phone, computer)
            assertEquals(listOf("Tea"), phone.repository.getHabits().map(Habit::name))
            assertEquals(Fixed.of(5), phone.repository.getDailyTotals()[water.id]?.get(today))
        }

    @Test
    fun largeAmountsAreSplitIntoPages() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.repository.importData(manyEntries(meditate, count = PAGE_SIZE * 2 + 10))
            computer.repository.importData(manyEntries(water, count = PAGE_SIZE + 10))

            assertEquals(SyncResult.Done, phone.sync())

            assertSameData(phone, computer)
            assertEquals(
                PAGE_SIZE * 3 + 20,
                phone.repository
                    .exportData()
                    .completions.size,
            )
            assertTrue(requests in 3..5, "$requests requests")
        }

    @Test
    fun aRepeatedRequestAfterALostAnswerIsSafe() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.repository.saveHabit(water)
            phone.sync()
            phone.repository.recordCompletion(water.id, today, at = t1)
            computer.repository.recordCompletion(water.id, today, at = t2)

            loseAnswer = { true }
            repeat(2) { assertEquals(SyncResult.Unreachable, phone.sync()) }
            loseAnswer = { false }
            requests = 0
            assertEquals(SyncResult.Done, phone.sync())

            assertEquals(1, requests, "It should continue, not start again")
            assertSameData(phone, computer)
            assertEquals(
                2,
                phone.repository
                    .exportData()
                    .completions.size,
            )
        }

    @Test
    fun anInterruptedSyncContinuesNextTime() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            computer.repository.importData(manyEntries(water, count = PAGE_SIZE * 3))

            loseAnswer = { it == 3 }
            assertEquals(SyncResult.Unreachable, phone.sync())
            assertEquals(PAGE_SIZE * 2, phone.repository.exportData().run { habits.size + completions.size })

            requests = 0
            loseAnswer = { false }
            assertEquals(SyncResult.Done, phone.sync())
            assertEquals(2, requests, "Only the last two pages were missing")
            assertSameData(phone, computer)
        }

    @Test
    fun threeDevicesEndWithTheSameData() =
        runBlocking {
            repeat(5) { seed ->
                val random = Random(seed)
                val computer = Computer()
                val phones = List(3) { Phone(computer) }
                phones.first().repository.apply {
                    saveHabit(meditate)
                    saveHabit(water)
                }
                phones.forEach { it.sync() }

                repeat(3) {
                    for (repository in phones.map(Phone::repository) + computer.repository) {
                        repeat(5) { repository.changeAnything(random) }
                    }
                    loseAnswer = { random.nextInt(4) == 0 }
                    repeat(2) { phones.shuffled(random).forEach { it.sync() } }
                    loseAnswer = { false }
                    repeat(2) { phones.forEach { assertEquals(SyncResult.Done, it.sync()) } }

                    phones.forEach { assertSameData(it, computer) }
                }
            }
        }

    @Test
    fun noChangesAreMissedAfterTheComputerGetsAnOlderCopy() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.repository.saveHabit(water)
            phone.sync()
            val copy = computer.copyFiles()
            repeat(3) { phone.repository.recordCompletion(water.id, today, at = t1 + it.minutes) }
            phone.sync()

            // More changes than were lost, so the revisions alone look as if nothing had happened
            val restored = Computer(copy)
            repeat(9) { restored.repository.recordCompletion(water.id, today, at = t2 + it.minutes) }
            assertTrue(restored.lastRevision() > computer.lastRevision())
            val result = phone.sync(restored)

            assertEquals(SyncResult.Done, result)
            assertSameData(phone, restored)
            assertEquals(
                12,
                phone.repository
                    .exportData()
                    .completions.size,
            )
        }

    @Test
    fun noChangesAreMissedAfterThePhoneGetsAnOlderCopy() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.repository.saveHabit(water)
            phone.sync()
            val copy = phone.copyFiles()
            repeat(3) { phone.repository.recordCompletion(water.id, today, at = t1 + it.minutes) }
            phone.sync()
            computer.repository.recordCompletion(water.id, today, at = t2)
            phone.sync()

            val restored = Phone(computer, copy, phone.server)
            repeat(9) { restored.repository.recordCompletion(water.id, today, at = t2 + it.minutes) }

            assertEquals(SyncResult.Done, restored.sync())
            assertSameData(restored, computer)
            assertEquals(
                13,
                restored.repository
                    .exportData()
                    .completions.size,
            )
        }

    @Test
    fun aDeviceDoesNotSendBackWhatItReceived() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            computer.repository.importData(manyEntries(water, count = PAGE_SIZE * 2))

            assertEquals(SyncResult.Done, phone.sync())

            assertSameData(phone, computer)
            assertTrue(largestRequest < 1_000, "$largestRequest characters")
        }

    @Test
    fun theServerDoesNotSendBackWhatItReceived() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            computer.repository.saveHabit(meditate)

            val answer = computer.post(phone.server.key, encode(HabitData(habits = listOf(water))))

            assertEquals(HabitData(habits = listOf(meditate)), decodeResponse(answer.bodyAsText()).changes)
        }

    @Test
    fun anUnknownKeyChangesNothing() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer, server = SyncServer(Uuid.random(), computer.url, createDeviceKey()))
            computer.repository.saveHabit(water)
            phone.repository.importData(manyEntries(meditate, count = PAGE_SIZE))

            assertEquals(SyncResult.NotPaired, phone.sync())

            assertEquals(listOf(water), computer.repository.exportData().habits)
            assertEquals(listOf(meditate), phone.repository.exportData().habits)
            assertEquals(SyncProgress(), phone.repository.getSyncProgress(phone.server.id))
            assertEquals(HttpStatusCode.Unauthorized, computer.post(key = null, body = "{}").status)
        }

    @Test
    fun theServerKeepsOnlyAHashOfTheKey() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            phone.sync()

            val files = computer.directory.listDirectoryEntries().map { Files.readAllBytes(it).decodeToString() }
            assertTrue(files.any { hashDeviceKey(phone.server.key) in it })
            assertTrue(files.none { phone.server.key in it })
            assertTrue(phone.server.key !in "${phone.server}")
            assertNotEquals(createDeviceKey(), createDeviceKey())
        }

    @Test
    fun anotherProtocolVersionChangesNothing() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            val body = encodeMessage(SyncRequest.serializer(), SyncRequest(null, 0, HabitData(listOf(water))))

            val answer = computer.post(phone.server.key, body, version = SYNC_PROTOCOL_VERSION + 1)

            assertEquals(HttpStatusCode.UpgradeRequired, answer.status)
            assertEquals(SYNC_PROTOCOL_VERSION.toString(), answer.headers[VERSION_HEADER])
            assertEquals("""{"reason":"OTHER_VERSION"}""", answer.bodyAsText())
            assertEquals(HabitData(), computer.repository.exportData())
        }

    @Test
    fun aServerWithAnotherVersionIsRecognized() =
        runBlocking {
            val computer = Computer()
            val newer = SYNC_PROTOCOL_VERSION + 1
            val url =
                startServer {
                    routing {
                        post(SYNC_PATH) {
                            call.response.headers.append(VERSION_HEADER, newer.toString())
                            call.respondText("something new")
                        }
                    }
                }
            val phone = Phone(computer, server = SyncServer(Uuid.random(), url, createDeviceKey()))
            phone.repository.saveHabit(water)

            assertEquals(SyncResult.OtherVersion(newer), phone.sync())
            assertEquals(SyncProgress(), phone.repository.getSyncProgress(phone.server.id))
        }

    @Test
    fun somethingElseAtTheAddressCountsAsUnreachable() =
        runBlocking {
            val computer = Computer()
            val other = startServer { routing { post(SYNC_PATH) { call.respondText("Welcome to your router") } } }
            for (url in listOf(other, "http://127.0.0.1:1", "http://dailycommit.invalid")) {
                val phone = Phone(computer, server = SyncServer(Uuid.random(), url, createDeviceKey()))
                assertEquals(SyncResult.Unreachable, phone.sync(), url)
            }
        }

    @Test
    fun recordsThatAnImportWouldRejectChangeNothing() =
        runBlocking {
            val computer = Computer()
            val phone = Phone(computer)
            val entry = HabitCompletion(habitId = water.id, date = today, createdAt = t1)
            val valid = encodeMessage(SyncRequest.serializer(), request(HabitData(listOf(water), listOf(entry))))
            val huge = entry.copy(id = Uuid.random(), value = Fixed(Long.MAX_VALUE))
            val invalid =
                mapOf(
                    "not JSON" to "Hello",
                    "cut off" to valid.dropLast(5),
                    "blank name" to valid.replace("\"Water\"", "\" \""),
                    "unknown icon" to valid.replace("TERMINAL", "ROCKET"),
                    "date outside the calendar" to valid.replace("$today", "-999999999-01-01"),
                    "time that cannot be stored" to valid.replace("$t1", "9999-01-01T00:00:00Z"),
                    "repeated entry" to encode(HabitData(completions = listOf(entry, entry))),
                    "day that is too large" to encode(HabitData(completions = listOf(entry, huge))),
                )

            for ((name, body) in invalid) {
                val answer = computer.post(phone.server.key, body)
                assertEquals(HttpStatusCode.BadRequest, answer.status, name)
                assertEquals("""{"reason":"INVALID_DATA"}""", answer.bodyAsText(), name)
                assertEquals(HabitData(), computer.repository.exportData(), name)
            }
            assertEquals(HttpStatusCode.OK, computer.post(phone.server.key, valid).status)
        }

    private fun request(changes: HabitData) = SyncRequest(checkpoint = null, receivedRevision = 0, changes = changes)

    private fun encode(changes: HabitData) = encodeMessage(SyncRequest.serializer(), request(changes))

    private suspend fun assertSameData(
        first: Device,
        second: Device,
    ) {
        val expected = first.repository.exportData()
        val actual = second.repository.exportData()
        assertEquals(expected.habits.sortedBy(Habit::id), actual.habits.sortedBy(Habit::id))
        assertEquals(
            expected.completions.sortedBy(HabitCompletion::id),
            actual.completions.sortedBy(HabitCompletion::id),
        )
    }

    private fun manyEntries(
        habit: Habit,
        count: Int,
    ) = HabitData(
        habits = listOf(habit),
        completions =
            List(count) {
                HabitCompletion(habitId = habit.id, date = today.plus(-it, DateTimeUnit.DAY), createdAt = t1)
            },
    )

    private suspend fun HabitRepository.changeAnything(random: Random) {
        val at = t1 + random.nextInt(5).minutes
        val habit = getHabits().ifEmpty { return }.random(random)
        when (random.nextInt(8)) {
            0 -> saveHabit(habit.edit(name = "Name ${random.nextInt(3)}", at = at))
            1 -> undoLatestCompletion(habit.id, today, at)
            in 2..4 -> replaceDay(habit.id, today, total = Fixed.of(random.nextInt(4)), at = at)
            5 -> if (random.nextInt(4) == 0) deleteHabit(habit.id, at)
            else -> recordCompletion(habit.id, today, at = at)
        }
    }

    private fun startServer(module: Application.() -> Unit): String {
        val server = embeddedServer(Netty, port = 0, host = "127.0.0.1", module = module).start()
        servers += server
        val port =
            runBlocking {
                server.engine
                    .resolvedConnectors()
                    .single()
                    .port
            }
        return "http://127.0.0.1:$port"
    }

    private fun newDirectory(): Path = directory.resolve(Uuid.random().toString()).createDirectory()

    private abstract inner class Device(
        val directory: Path,
    ) {
        protected val database = HabitDatabase(directory).also { databases += it }
        val repository: HabitRepository = database.repository

        suspend fun lastRevision(): Long = repository.getChanges(0).lastRevision

        /** Copies the database as a backup would. */
        fun copyFiles(): Path {
            val copy = newDirectory()
            for (file in directory.listDirectoryEntries("*.db*")) file.copyTo(copy.resolve(file.name))
            return copy
        }
    }

    private inner class Computer(
        directory: Path = newDirectory(),
    ) : Device(directory) {
        val pairedDevices: PairedDeviceRepository = database.pairedDevices
        val url = startServer { routing { syncRoutes(repository, pairedDevices) } }

        suspend fun post(
            key: String?,
            body: String,
            version: Int = SYNC_PROTOCOL_VERSION,
        ): HttpResponse =
            http.post("$url/$SYNC_PATH") {
                header(VERSION_HEADER, version)
                key?.let { bearerAuth(it) }
                setBody(TextContent(body, ContentType.Application.Json))
            }
    }

    private inner class Phone(
        computer: Computer,
        directory: Path = newDirectory(),
        server: SyncServer? = null,
    ) : Device(directory) {
        val server = server ?: pairWith(computer)
        private val client = SyncClient(repository, http)

        suspend fun sync(computer: Computer? = null): SyncResult =
            client.sync(if (computer == null) server else SyncServer(server.id, computer.url, server.key))

        private fun pairWith(computer: Computer): SyncServer {
            val key = createDeviceKey()
            runBlocking { computer.pairedDevices.addDevice(PairedDevice(Uuid.random(), hashDeviceKey(key))) }
            return SyncServer(id = Uuid.random(), url = computer.url, key = key)
        }
    }
}
