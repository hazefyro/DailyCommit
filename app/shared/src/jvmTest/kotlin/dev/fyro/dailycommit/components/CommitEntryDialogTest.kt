package dev.fyro.dailycommit.components

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.EventThreadRunner
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitType
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(EventThreadRunner::class)
class CommitEntryDialogTest {
    private var logged: Pair<Fixed, String?>? = null
    private var dismissed = false
    private var undone = false
    private var time = 0L
    private val scene =
        ImageComposeScene(400, 800, Density(1f), Dispatchers.Unconfined) {
            DailyCommitTheme {
                CommitEntryDialog(
                    habit = Habit(name = "Read", type = HabitType.MEASURABLE, unit = "pages"),
                    date = LocalDate(2026, 12, 25),
                    currentTotal = Fixed.of(5),
                    onConfirm = { amount, note -> logged = amount to note },
                    onDismiss = { dismissed = true },
                    onUndoLatest = { undone = true },
                )
            }
        }

    @AfterTest
    fun close() = scene.close()

    @Test
    fun rejectsZeroThenLogsOnlyTheNewAmountAndTrimmedNote() {
        draw()
        enter("Amount (pages)", "0")
        tap("Log")
        assertNull(logged)
        assertTrue(nodes().any { SemanticsProperties.Error in it.config })

        enter("Amount (pages)", "2.5")
        enter("Note, optional", "  Chapter 2  ")
        tap("Log")
        assertEquals(Fixed.of(2.5) to "Chapter 2", logged)
    }

    @Test
    fun cancellingDiscardsTheDraftWithoutUndoing() {
        draw()
        enter("Amount (pages)", "1")
        tap("Cancel")
        assertTrue(dismissed && !undone)
        assertNull(logged)
    }

    @Test
    fun undoDoesNotSubmitTheDraft() {
        draw()
        tap("Undo latest entry")
        assertTrue(undone && !dismissed)
        assertNull(logged)
    }

    private fun nodes() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun enter(
        label: String,
        value: String,
    ) {
        val field = nodes().first { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        assertTrue(field.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(value)))
        draw()
    }

    private fun tap(label: String) {
        val button =
            nodes().first { node ->
                SemanticsActions.OnClick in node.config &&
                    node.config
                        .getOrNull(SemanticsProperties.Text)
                        .orEmpty()
                        .any { it.text == label }
            }
        assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
        draw()
    }

    private fun draw() =
        repeat(5) {
            time += 16_000_000L
            scene.render(time).close()
        }
}
