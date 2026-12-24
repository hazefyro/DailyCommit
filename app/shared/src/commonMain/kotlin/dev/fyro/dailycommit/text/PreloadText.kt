package dev.fyro.dailycommit.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.allPluralStringResources
import dev.fyro.dailycommit.resources.allStringResources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.MissingResourceException
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jetbrains.compose.resources.rememberResourceEnvironment

/**
 * Reads all text of the interface, so that it is in memory when a screen needs it.
 *
 * Otherwise each text is read from its file when it shows up for the first time. That slows down the first frame of
 * a screen, and on the web the text is empty until it is read.
 */
@OptIn(ExperimentalResourceApi::class)
suspend fun preloadText(environment: ResourceEnvironment = getSystemResourceEnvironment()) {
    try {
        for (text in Res.allStringResources.values) getString(environment, text)
        for (text in Res.allPluralStringResources.values) getPluralString(environment, text, quantity = 0)
    } catch (_: MissingResourceException) {
        // A web page that lost its connection, for example. Each text is read again when it is needed.
    }
}

/** Waits for the first frame, because the start of the app matters more. */
@Composable
internal fun PreloadTextEffect() {
    val environment = rememberResourceEnvironment()
    LaunchedEffect(environment) {
        withFrameNanos {}
        withContext(Dispatchers.Default) { preloadText(environment) }
    }
}
