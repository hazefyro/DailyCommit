package dev.fyro.dailycommit

import java.net.InetAddress
import java.net.Socket
import java.net.SocketException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SingleInstanceTest {
    private val directory: Path = Files.createTempDirectory("dailycommit-test")
    private val shown = LinkedBlockingQueue<Unit>()

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    @Test
    fun aSecondCopyShowsTheFirstOne() {
        assertNotNull(SingleInstance.acquire(directory)).use { first ->
            first.onSecondLaunch { shown.add(Unit) }

            repeat(2) {
                assertNull(SingleInstance.acquire(directory))
                assertTrue(SingleInstance.showOther(directory))
                assertNotNull(shown.poll(5, TimeUnit.SECONDS))
            }
        }
    }

    @Test
    fun theNextCopyStartsAfterTheFirstOneCloses() {
        assertNotNull(SingleInstance.acquire(directory)).close()

        assertNotNull(SingleInstance.acquire(directory)).close()
    }

    @Test
    fun copiesWithOtherDataDoNotMeet() {
        val other = Files.createDirectory(directory.resolve("other"))
        assertNotNull(SingleInstance.acquire(directory)).use {
            assertNotNull(SingleInstance.acquire(other)).close()
        }
    }

    @Test
    fun ignoresOtherVisitorsOfThePort() {
        assertNotNull(SingleInstance.acquire(directory)).use { first ->
            first.onSecondLaunch { shown.add(Unit) }
            val port = directory.resolve("app.port").readText().toInt()
            Socket(InetAddress.getLoopbackAddress(), port).use {
                it.getOutputStream().write("GET / HTTP/1.1 and more".toByteArray())
                try {
                    it.getInputStream().read()
                } catch (_: SocketException) {
                    // The app hangs up without reading everything, which can also arrive as a reset.
                }
            }
            assertNull(shown.poll(200, TimeUnit.MILLISECONDS))

            assertTrue(SingleInstance.showOther(directory))
            assertNotNull(shown.poll(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun givesUpWhenNobodyAnswers() {
        assertFalse(SingleInstance.showOther(directory))
        directory.resolve("app.port").writeText("not a port")
        assertFalse(SingleInstance.showOther(directory))
    }
}
