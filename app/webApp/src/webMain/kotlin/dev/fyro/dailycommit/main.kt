package dev.fyro.dailycommit

import androidx.compose.ui.window.ComposeViewport
import dev.fyro.dailycommit.text.preloadText

suspend fun main() {
    val t =
        kotlin.time.TimeSource.Monotonic
            .markNow()
    preloadText()
    ComposeViewport {
        App()
    }
}
