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
import java.io.IOException

private const val JSON_TYPE = "application/json"

// Many file providers do not know the type of a JSON file, so the picker must not hide any files.
private const val ANY_TYPE = "*/*"

/** Far more than years of entries. Keeps a video picked by mistake out of memory. */
private const val MAX_FILE_BYTES = 50L * 1024 * 1024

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
            resolver.openAssetFileDescriptor(uri, "r")?.use { file ->
                if (file.length > MAX_FILE_BYTES) return@use null
                file.createInputStream().use { it.readBytes().decodeToString() }
            }
        }

    override suspend fun write(text: String): Boolean =
        accessFile {
            // "wt" also clears a file that already had content.
            resolver.openOutputStream(uri, "wt")?.use { it.write(text.encodeToByteArray()) }
        } != null

    private suspend fun <T> accessFile(action: () -> T?): T? =
        withContext(Dispatchers.IO) {
            try {
                action()
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
}
