package dev.fyro.dailycommit

import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import kotlin.concurrent.thread

private const val LOCK_FILE = "app.lock"
private const val PORT_FILE = "app.port"
private const val SHOW_REQUEST = "DailyCommit show"
private const val SHOW_REPLY = "DailyCommit shown"
private const val REPLY_TIMEOUT_MILLIS = 1_000

/** The first copy may still be starting, so its port can come a bit later than its lock. */
private const val SHOW_ATTEMPTS = 20
private const val ATTEMPT_PAUSE_MILLIS = 100L

/**
 * Makes sure that only one copy of the app uses a data directory.
 *
 * The first copy holds a lock on a file, which the system releases even after a crash. It also listens on a port
 * that only this computer can reach, where a second copy asks it to show its window.
 */
internal class SingleInstance private constructor(
    @Suppress("unused") private val lock: FileChannel,
    private val server: ServerSocket,
) : AutoCloseable {
    /** Calls [show] on a background thread each time someone starts the app again. */
    fun onSecondLaunch(show: () -> Unit) {
        thread(isDaemon = true, name = "second-launch") {
            while (!server.isClosed) {
                try {
                    server.accept().use { if (it.answerShowRequest()) show() }
                } catch (_: IOException) {
                    // Someone else connected or left early. Wait for the next one.
                }
            }
        }
    }

    override fun close() {
        server.close()
        lock.close()
    }

    companion object {
        /** Null when another copy already uses the [directory]. */
        fun acquire(directory: Path): SingleInstance? {
            val channel = FileChannel.open(directory.resolve(LOCK_FILE), CREATE, WRITE)
            val isFirst =
                try {
                    channel.tryLock() != null
                } catch (_: OverlappingFileLockException) {
                    // The other copy is in this process, as in tests.
                    false
                }
            if (!isFirst) {
                channel.close()
                return null
            }
            val server = ServerSocket(0, 0, InetAddress.getLoopbackAddress())
            Files.writeString(directory.resolve(PORT_FILE), server.localPort.toString())
            return SingleInstance(channel, server)
        }

        /** Asks the copy that uses the [directory] to show its window. False when it does not answer. */
        fun showOther(directory: Path): Boolean {
            repeat(SHOW_ATTEMPTS) {
                if (requestShow(directory)) return true
                Thread.sleep(ATTEMPT_PAUSE_MILLIS)
            }
            return false
        }

        private fun requestShow(directory: Path): Boolean =
            try {
                val port = Files.readString(directory.resolve(PORT_FILE)).trim().toInt()
                Socket().use { socket ->
                    socket.soTimeout = REPLY_TIMEOUT_MILLIS
                    socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), REPLY_TIMEOUT_MILLIS)
                    socket.getOutputStream().write("$SHOW_REQUEST\n".toByteArray())
                    socket.getInputStream().bufferedReader().readLine() == SHOW_REPLY
                }
            } catch (_: IOException) {
                false
            } catch (_: IllegalArgumentException) {
                // The port is not written yet.
                false
            }
    }
}

/** Answers only another copy of the app, and nothing else that finds the port, such as a web page. */
private fun Socket.answerShowRequest(): Boolean {
    soTimeout = REPLY_TIMEOUT_MILLIS
    val request = getInputStream().readNBytes(SHOW_REQUEST.length + 1).decodeToString()
    val isShowRequest = request == "$SHOW_REQUEST\n"
    if (isShowRequest) getOutputStream().write("$SHOW_REPLY\n".toByteArray())
    return isShowRequest
}
