package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import dev.fyro.dailycommit.data.HabitDatabase
import dev.fyro.dailycommit.desktop.resources.Res
import dev.fyro.dailycommit.desktop.resources.already_running
import dev.fyro.dailycommit.desktop.resources.app_icon
import dev.fyro.dailycommit.desktop.resources.data_folder_error
import dev.fyro.dailycommit.desktop.resources.database_error
import dev.fyro.dailycommit.settings.SettingsStore
import dev.fyro.dailycommit.settings.SyncControl
import dev.fyro.dailycommit.sync.syncRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import java.awt.Desktop
import java.awt.Dimension
import java.awt.EventQueue
import java.awt.desktop.AppReopenedListener
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JOptionPane
import javax.swing.UIManager
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

internal const val APP_NAME = "DailyCommit"
private val MINIMUM_SIZE = Dimension(380, 520)

/** Long enough for any change, and short enough that the system does not call the app frozen. */
private val SAVE_TIMEOUT = 3.seconds

fun main(arguments: Array<String>) {
    val isInBackground = BACKGROUND_ARGUMENT in arguments
    val directory = dataDirectory()
    useSystemColorInMenuBar()
    try {
        Files.createDirectories(directory)
        val instance = SingleInstance.acquire(directory)
        when {
            instance != null -> runApp(directory, instance, isInBackground)
            isInBackground -> Unit
            !SingleInstance.showOther(directory) -> showError(runBlocking { getString(Res.string.already_running) })
        }
    } catch (_: IOException) {
        showError(runBlocking { getString(Res.string.data_folder_error, directory.toString()) })
    }
}

private fun runApp(
    directory: Path,
    instance: SingleInstance,
    isInBackground: Boolean,
) {
    val database = HabitDatabase(directory)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Runs next to the rest of the start, to save time.
    val canOpen = scope.async { database.canOpen() }
    val settingsStorage = FileSettingsStorage(directory.resolve("settings.properties"))
    val settingsStore = SettingsStore(settingsStorage)
    val windowMemory = WindowMemory(settingsStorage)
    if (!runBlocking { canOpen.await() }) {
        showError(runBlocking { getString(Res.string.database_error, database.file.toString()) })
        return
    }
    val sync =
        DesktopSync(directory, settingsStorage, loginItem(), keepsRunning = isTraySupported, scope) {
            syncRoutes(database.repository, database.pairedDevices)
        }
    // Runs for every way to close the app: its window, the Quit command, and logging out of the system.
    Runtime.getRuntime().addShutdownHook(
        thread(start = false) {
            windowMemory.save()
            runBlocking { withTimeoutOrNull(SAVE_TIMEOUT) { database.finishWrites() } }
        },
    )

    application { DesktopApp(database, settingsStore, windowMemory, instance, sync, isInBackground) }
}

/** The window, and the icon that keeps the app running without it while sync is on. */
@Composable
private fun ApplicationScope.DesktopApp(
    database: HabitDatabase,
    settingsStore: SettingsStore,
    windowMemory: WindowMemory,
    instance: SingleInstance,
    sync: SyncControl,
    isInBackground: Boolean,
) {
    val syncState by sync.state.collectAsState()
    val hasTray = syncState.isOn && syncState.keepsRunning
    var isWindowOpen by remember { mutableStateOf(!(isInBackground && hasTray)) }
    var showRequests by remember { mutableIntStateOf(0) }
    val show: () -> Unit = {
        isWindowOpen = true
        showRequests += 1
    }

    LaunchedEffect(Unit) {
        instance.onSecondLaunch { EventQueue.invokeLater { show() } }
        onDockClick(show)
    }
    if (hasTray) {
        SyncTray(status = syncState.status, onOpen = show, onQuit = ::exitApplication)
    }
    if (isWindowOpen) {
        MainWindow(
            windowMemory = windowMemory,
            showRequests = showRequests,
            onClose = { if (hasTray) isWindowOpen = false else exitApplication() },
        ) {
            App(repository = database.repository, settingsStore = settingsStore, syncControl = sync)
        }
    }
}

/** Comes in front of other windows each time [showRequests] grows. */
@Composable
private fun MainWindow(
    windowMemory: WindowMemory,
    showRequests: Int,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Window(
        onCloseRequest = onClose,
        state = windowMemory.state,
        title = APP_NAME,
        icon = painterResource(Res.drawable.app_icon),
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = MINIMUM_SIZE
            windowMemory.followChanges()
        }
        LaunchedEffect(showRequests) {
            if (showRequests == 0) return@LaunchedEffect
            windowMemory.state.isMinimized = false
            window.toFront()
            requestForeground()
        }
        content()
    }
}

/** On macOS the app stays in the Dock without a window, and a click there has to bring the window back. */
private fun onDockClick(show: () -> Unit) {
    if (!Desktop.isDesktopSupported()) return
    val desktop = Desktop.getDesktop()
    if (desktop.isSupported(Desktop.Action.APP_EVENT_REOPENED)) {
        desktop.addAppEventListener(AppReopenedListener { show() })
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
