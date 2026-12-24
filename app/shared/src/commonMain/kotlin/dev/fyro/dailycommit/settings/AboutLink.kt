package dev.fyro.dailycommit.settings

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.UriHandler
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.settings_browser_failed
import dev.fyro.dailycommit.resources.settings_developer
import dev.fyro.dailycommit.resources.settings_source_code
import dev.fyro.dailycommit.resources.settings_website
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.uiText
import org.jetbrains.compose.resources.StringResource

/** Web pages about the app and its developer. */
enum class AboutLink(
    internal val label: StringResource,
    /** A name, so it is the same in every language. */
    val value: String,
    val url: String,
) {
    DEVELOPER(Res.string.settings_developer, "hazefyro", "https://github.com/hazefyro"),
    WEBSITE(Res.string.settings_website, "haze.fyro.dev", "https://haze.fyro.dev"),
    SOURCE_CODE(Res.string.settings_source_code, "GitHub", "https://github.com/hazefyro/DailyCommit"),
    ;

    internal val icon: ImageVector
        get() =
            when (this) {
                DEVELOPER -> DailyCommitIcons.User
                WEBSITE -> DailyCommitIcons.Globe
                SOURCE_CODE -> DailyCommitIcons.Code
            }
}

/** Returns false when nothing can open the page. Every platform reports that with a different exception. */
internal fun UriHandler.tryOpen(url: String): Boolean = runCatching { openUri(url) }.isSuccess

/** Names the address, so the user can still type it in somewhere else. */
internal fun browserFailureText(url: String): UiText =
    uiText(Res.string.settings_browser_failed, url.removePrefix("https://"))
