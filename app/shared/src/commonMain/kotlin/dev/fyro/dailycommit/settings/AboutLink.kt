package dev.fyro.dailycommit.settings

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.UriHandler
import dev.fyro.dailycommit.components.DailyCommitIcons

/** Web pages about the app and its developer. */
enum class AboutLink(
    val label: String,
    val value: String,
    val url: String,
) {
    DEVELOPER("Developer", "hazefyro", "https://github.com/hazefyro"),
    WEBSITE("Website", "haze.fyro.dev", "https://haze.fyro.dev"),
    SOURCE_CODE("Source code", "GitHub", "https://github.com/hazefyro/DailyCommit"),
    ;

    internal val icon: ImageVector
        get() =
            when (this) {
                DEVELOPER -> DailyCommitIcons.User
                WEBSITE -> DailyCommitIcons.Globe
                SOURCE_CODE -> DailyCommitIcons.Code
            }

    /** Names the address, so the user can still type it in somewhere else. */
    internal val failureMessage: String
        get() = "The browser could not be opened. The address is ${url.removePrefix("https://")}"
}

/** Returns false when nothing can open the page. Every platform reports that with a different exception. */
internal fun UriHandler.tryOpen(link: AboutLink): Boolean = runCatching { openUri(link.url) }.isSuccess
