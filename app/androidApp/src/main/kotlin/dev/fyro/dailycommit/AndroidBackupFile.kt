package dev.fyro.dailycommit

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.fyro.dailycommit.settings.BackupFile
import dev.fyro.dailycommit.settings.BackupFilePicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private const val JSON_TYPE = "application/json"

// Many file providers do not know the type of a JSON file, so the picker must not hide any files.
private const val ANY_TYPE = "*/*"

/** Far more than years of entries. Keeps a video picked by mistake out of memory. */
private const val MAX_FILE_BYTES = 50 * 1024 * 1024

/** Uses the system file picker, which needs no storage permission. */
@Composable
fun rememberBackupFilePicker(
    onCreated: (BackupFile) -> Unit,
    onOpened: (BackupFile) -> Unit,
): BackupFilePicker {
    val resolver = LocalContext.current.applicationContext.contentResolver
    val createLauncher =
        rememberLauncherForActivityResult(CreateDocument(JSON_TYPE)) { uri ->
            if (uri != null) onCreated(AndroidBackupFile(resolver, uri))
        }
    val openLauncher =
        rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null) onOpened(AndroidBackupFile(resolver, uri))
        }
    return BackupFilePicker(
        createFile = createLauncher::launch,
        openFile = { openLauncher.launch(arrayOf(ANY_TYPE)) },
    )
}

private class AndroidBackupFile(
    private val resolver: ContentResolver,
    private val uri: Uri,
) : BackupFile {
    override suspend fun read(): String? =
        accessFile {
            resolver.openInputStream(uri)?.use { it.readUpTo(MAX_FILE_BYTES)?.decodeToString() }
        }

    override suspend fun write(text: String): Boolean =
        accessFile {
            // "wt" also clears a file that already had content.
            resolver.openOutputStream(uri, "wt")?.use { it.write(text.encodeToByteArray()) }
        } != null

    // The app that owns the file may throw anything, for example when it does not support writing.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> accessFile(action: () -> T?): T? =
        withContext(Dispatchers.IO) {
            try {
                action()
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
}

/** Null when there are more than [limit] bytes. Cloud files may not know their size before they are read. */
private fun InputStream.readUpTo(limit: Int): ByteArray? {
    val content = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) return content.toByteArray()
        if (content.size() + count > limit) return null
        content.write(buffer, 0, count)
    }
}
