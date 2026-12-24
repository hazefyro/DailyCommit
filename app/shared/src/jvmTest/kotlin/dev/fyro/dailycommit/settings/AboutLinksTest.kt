package dev.fyro.dailycommit.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.fyro.dailycommit.DailyCommitTheme
import kotlinx.coroutines.Dispatchers
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val FRAME_NANOS = 16_000_000L

class AboutLinksTest {
    private val opened = mutableListOf<String>()
    private var openUri: (String) -> Unit = { opened += it }
    private var time = 0L
    private val scene =
        ImageComposeScene(400, 1200, Density(1f), Dispatchers.Unconfined) {
            val uriHandler =
                object : UriHandler {
                    override fun openUri(uri: String) = this@AboutLinksTest.openUri(uri)
                }
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                DailyCommitTheme {
                    SettingsScreen(
                        page = SettingsPage.Main,
                        uiState = SettingsUiState(page = SettingsPage.Main),
                        appVersion = "1.0.0",
                        onBack = {},
                        onOpenPage = {},
                        onSelectTheme = {},
                        onRestoreHabit = {},
                        onDeleteHabit = {},
                    )
                }
            }
        }

    @AfterTest
    fun close() = scene.close()

    @Test
    fun everyRowOpensItsPageInTheBrowser() {
        for (label in listOf("Developer", "Website", "Source code")) tap(label)

        assertEquals(
            listOf(
                "https://github.com/hazefyro",
                "https://haze.fyro.dev",
                "https://github.com/hazefyro/DailyCommit",
            ),
            opened,
        )
        assertTrue(texts().none { "could not be opened" in it })
    }

    @Test
    fun aMessageShowsTheAddressWhenNothingCanOpenIt() {
        // Android, desktop without a browser, and desktop with a broken one.
        val failures =
            listOf(IllegalArgumentException(), UnsupportedOperationException(), IOException())
        for ((failure, link) in failures.zip(AboutLink.entries)) {
            openUri = { throw failure }
            tap(link.label)

            assertEquals(listOf(link.failureMessage), texts().filter { "could not be opened" in it })
        }
    }

    private fun tap(label: String) {
        draw()
        val row = nodes().single { label in it.texts() && SemanticsActions.OnClick in it.config }
        val click = row.config[SemanticsActions.OnClick]
        assertEquals("Open in the browser", click.label)
        assertNotNull(click.action).invoke()
        draw()
    }

    private fun nodes(): List<SemanticsNode> =
        scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun texts() = nodes().flatMap { it.texts() }

    private fun SemanticsNode.texts() = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    /** Long enough for the message at the bottom to replace the previous one. */
    private fun draw() =
        repeat(60) {
            time += FRAME_NANOS
            scene.render(time).close()
        }
}
