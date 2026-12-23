package dev.fyro.dailycommit.settings

import androidx.compose.runtime.Composable

/** A file that the user picked. */
interface BackupFile {
    /** Null when the file cannot be read. */
    suspend fun read(): String?

    /** False when the file could not be saved. */
    suspend fun write(text: String): Boolean
}

/** Opens the file picker of the system. */
class BackupFilePicker(
    val createFile: (suggestedName: String) -> Unit,
    val openFile: () -> Unit,
)

/** Creates the picker of a platform. It passes on the picked file, also after the app was restarted meanwhile. */
typealias BackupFilePickerFactory =
    @Composable (onCreated: (BackupFile) -> Unit, onOpened: (BackupFile) -> Unit) -> BackupFilePicker
