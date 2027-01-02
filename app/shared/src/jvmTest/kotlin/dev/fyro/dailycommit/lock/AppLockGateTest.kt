package dev.fyro.dailycommit.lock

import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.Dialog
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.EventThreadRunner
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration

private const val FRAME_NANOS = 16_000_000L

@RunWith(EventThreadRunner::class)
class AppLockGateTest {
    private val appLock =
        AppLock(
            SettingsStore().apply {
                setAppLock(true)
            },
            hasScreenLock = { true },
            uptime = { Duration.ZERO },
        ).apply { confirm() }
    private var unlockCalls = 0
    private var starts = 0
    private var time = 0L
    private val scene =
        ImageComposeScene(400, 800, Density(1f), Dispatchers.Unconfined) {
            DailyCommitTheme {
                AppLockGate(appLock, onUnlock = { unlockCalls++ }) {
                    val draft = rememberSaveable { "Draft ${++starts}" }
                    Text(draft)
                    Dialog(onDismissRequest = {}) { Text("Secret dialog") }
                }
            }
        }

    @AfterTest
    fun close() = scene.close()

    @Test
    fun theLockRemovesTheAppWithItsDialogsAndBringsItBackUnchanged() {
        assertEquals(setOf("Draft 1", "Secret dialog"), texts())

        appLock.onLeave()
        appLock.onReturn()
        val locked = texts()
        assertTrue("DailyCommit is locked" in locked)
        assertTrue(locked.none { it.startsWith("Draft") || it == "Secret dialog" })

        val unlock = nodes().single { SemanticsActions.OnClick in it.config }
        assertTrue(assertNotNull(unlock.config[SemanticsActions.OnClick].action).invoke())
        assertEquals(1, unlockCalls)

        appLock.confirm()
        assertEquals(setOf("Draft 1", "Secret dialog"), texts())
    }

    private fun texts(): Set<String> {
        repeat(5) {
            scene.render(time)
            time += FRAME_NANOS
        }
        return nodes()
            .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty() }
            .map { it.text }
            .toSet()
    }

    private fun nodes() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
}
