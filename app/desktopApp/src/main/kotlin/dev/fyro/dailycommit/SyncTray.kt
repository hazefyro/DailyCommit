package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Tray
import dev.fyro.dailycommit.desktop.resources.Res
import dev.fyro.dailycommit.desktop.resources.tray_icon
import dev.fyro.dailycommit.desktop.resources.tray_icon_macos
import dev.fyro.dailycommit.desktop.resources.tray_open
import dev.fyro.dailycommit.desktop.resources.tray_quit
import dev.fyro.dailycommit.desktop.resources.tray_sync_failed
import dev.fyro.dailycommit.desktop.resources.tray_sync_ready
import dev.fyro.dailycommit.desktop.resources.tray_sync_starting
import dev.fyro.dailycommit.settings.SyncStatus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val isMacOs = System.getProperty("os.name").startsWith("Mac")

/** Makes macOS draw the icon in the color of its menu bar. Call it before anything opens a window. */
internal fun useSystemColorInMenuBar() {
    System.setProperty("apple.awt.enableTemplateImages", "true")
}

/** The icon that stays in the menu bar or the system tray while the window is closed. */
@Composable
internal fun ApplicationScope.SyncTray(
    status: SyncStatus,
    onOpen: () -> Unit,
    onQuit: () -> Unit,
) {
    val open = stringResource(Res.string.tray_open)
    val quit = stringResource(Res.string.tray_quit)
    val statusText =
        stringResource(
            when (status) {
                SyncStatus.STARTING -> Res.string.tray_sync_starting
                SyncStatus.READY -> Res.string.tray_sync_ready
                SyncStatus.FAILED -> Res.string.tray_sync_failed
            },
        )
    Tray(
        icon = painterResource(if (isMacOs) Res.drawable.tray_icon_macos else Res.drawable.tray_icon),
        tooltip = APP_NAME,
        onAction = onOpen,
    ) {
        Item(open, onClick = onOpen)
        Item(statusText, enabled = false, onClick = {})
        Separator()
        Item(quit, onClick = onQuit)
    }
}
