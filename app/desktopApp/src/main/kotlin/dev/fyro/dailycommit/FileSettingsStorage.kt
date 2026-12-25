package dev.fyro.dailycommit

import dev.fyro.dailycommit.settings.SettingsStorage
import java.io.IOException
import java.io.StringReader
import java.io.StringWriter
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import java.util.Properties

/** Keeps settings in a small text [file]. Without a readable file it starts empty. */
internal class FileSettingsStorage(
    private val file: Path,
) : SettingsStorage {
    private val values = readFile()

    @Synchronized
    override fun read(key: String): String? = values.getProperty(key)

    @Synchronized
    override fun write(
        key: String,
        value: String,
    ) {
        if (values.setProperty(key, value) == value) return
        try {
            writeFile()
        } catch (_: IOException) {
            // The choice still works until the app closes, and the next change tries again.
        }
    }

    private fun readFile() =
        Properties().apply {
            try {
                load(StringReader(Files.readString(file)))
            } catch (_: IOException) {
                clear()
            } catch (_: IllegalArgumentException) {
                clear()
            }
        }

    /** Replaces the file in one step, so that a crash or a power cut leaves the old or the new one. */
    private fun writeFile() {
        val text = StringWriter().also { values.store(it, null) }.toString()
        val newFile = file.resolveSibling("${file.fileName}.new")
        FileChannel.open(newFile, CREATE, TRUNCATE_EXISTING, WRITE).use { channel ->
            val bytes = ByteBuffer.wrap(text.toByteArray())
            while (bytes.hasRemaining()) channel.write(bytes)
            channel.force(true)
        }
        Files.move(newFile, file, ATOMIC_MOVE, REPLACE_EXISTING)
    }
}
