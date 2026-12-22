package dev.fyro.dailycommit

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dev.fyro.dailycommit.desktop.resources.Res
import dev.fyro.dailycommit.desktop.resources.app_icon
import org.jetbrains.compose.resources.painterResource

fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "DailyCommit",
            icon = painterResource(Res.drawable.app_icon),
        ) {
            App()
        }
    }
