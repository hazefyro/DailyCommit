package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dev.fyro.dailycommit.data.HabitDatabase
import dev.fyro.dailycommit.desktop.resources.Res
import dev.fyro.dailycommit.desktop.resources.already_running
import dev.fyro.dailycommit.desktop.resources.app_icon
import dev.fyro.dailycommit.desktop.resources.data_folder_error
import dev.fyro.dailycommit.desktop.resources.database_error
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import java.awt.Desktop
import java.awt.Dimension
import java.awt.EventQueue
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JOptionPane
import javax.swing.UIManager
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

private const val APP_NAME = "DailyCommit"
private val MINIMUM_SIZE = Dimension(380, 520)

/** Long enough for any change, and short enough that the system does not call the app frozen. */
private val SAVE_TIMEOUT = 3.seconds

fun main() {
    val directory = dataDirectory()
    try {
        Files.createDirectories(directory)
        val instance = SingleInstance.acquire(directory)
        when {
            instance != null -> runApp(directory, instance)
            !SingleInstance.showOther(directory) -> showError(runBlocking { getString(Res.string.already_running) })
        }
    } catch (_: IOException) {
        showError(runBlocking { getString(Res.string.data_folder_error, directory.toString()) })
    }
}

private fun runApp(
    directory: Path,
    instance: SingleInstance,
) {
    val database = HabitDatabase(directory)
    // Runs next to the rest of the start, to save time.
    val canOpen = CoroutineScope(Dispatchers.IO).async { database.canOpen() }
    val settingsStorage = FileSettingsStorage(directory.resolve("settings.properties"))
    val settingsStore = SettingsStore(settingsStorage)
    val windowMemory = WindowMemory(settingsStorage)
    if (!runBlocking { canOpen.await() }) {
        showError(runBlocking { getString(Res.string.database_error, database.file.toString()) })
        return
    }
    // Runs for every way to close the app: its window, the Quit command, and logging out of the system.
    Runtime.getRuntime().addShutdownHook(
        thread(start = false) {
            windowMemory.save()
            runBlocking { withTimeoutOrNull(SAVE_TIMEOUT) { database.finishWrites() } }
        },
    )

    application { MainWindow(database, settingsStore, windowMemory, instance) }
}

@Composable
private fun ApplicationScope.MainWindow(
    database: HabitDatabase,
    settingsStore: SettingsStore,
    windowMemory: WindowMemory,
    instance: SingleInstance,
) {
    Window(
        onCloseRequest = ::exitApplication,
        state = windowMemory.state,
        title = APP_NAME,
        icon = painterResource(Res.drawable.app_icon),
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = MINIMUM_SIZE
            instance.onSecondLaunch {
                EventQueue.invokeLater {
                    windowMemory.state.isMinimized = false
                    window.toFront()
                    requestForeground()
                }
            }
            windowMemory.followChanges()
        }
        App(repository = database.repository, settingsStore = settingsStore)
    }
}

/** On macOS a window alone cannot come in front of other apps. */
private fun requestForeground() {
    if (!Desktop.isDesktopSupported()) return
    val desktop = Desktop.getDesktop()
    if (desktop.isSupported(Desktop.Action.APP_REQUEST_FOREGROUND)) desktop.requestForeground(true)
}

private fun showError(message: String) {
    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
    JOptionPane.showMessageDialog(null, message, APP_NAME, JOptionPane.ERROR_MESSAGE)
}
