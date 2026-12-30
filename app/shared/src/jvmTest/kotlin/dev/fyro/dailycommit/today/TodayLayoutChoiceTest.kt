package dev.fyro.dailycommit.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.EventThreadRunner
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val FRAME_NANOS = 16_000_000L
private const val WIDTH = 1000

@RunWith(EventThreadRunner::class)
class TodayLayoutChoiceTest {
    private val today = LocalDate(2026, 12, 24)
    private var isWide by mutableStateOf(true)
    private var layoutMode by mutableStateOf(TodayLayoutMode.CARDS)
    private var habits by mutableStateOf(listOf(Habit(name = "Read")))
    private var time = 0L
    private val scene =
        ImageComposeScene(WIDTH, 420, Density(1f), Dispatchers.Unconfined) {
            DailyCommitTheme(wide = isWide) {
                TodayScreen(
                    uiState =
                        TodayUiState(
                            today = today,
                            weekDates = weekDatesFor(today),
                            habits = habits.map { buildTodayHabitItem(it, emptyMap(), today, TimeZone.UTC) },
                            summary = habits.dailySummary(emptyMap(), today),
                            layoutMode = layoutMode,
                        ),
                    onOpenSettings = {},
                    onSelectLayoutMode = { layoutMode = it },
                    onOpenCreateDialog = {},
                    onDismissCreateDialog = {},
                    onCreateHabit = {},
                    onQuickAction = {},
                    onOpenDetails = {},
                    onOpenDay = { _, _ -> },
                )
            }
        }

    @AfterTest
    fun close() = scene.close()

    @Test
    fun everyWindowChoosesTheLayoutFromTheMenu() {
        for (wide in listOf(true, false)) {
            isWide = wide
            layoutMode = TodayLayoutMode.CARDS
            draw()
            assertEquals(emptyList(), choices(), "wide: $wide")

            tap(node("Layout: Cards"))
            assertEquals(listOf("Cards", "Week", "Compact"), choices())
            tap(node("Compact"))

            assertEquals(TodayLayoutMode.COMPACT, layoutMode)
            assertEquals(emptyList(), choices())
            assertNotNull(node("Layout: Compact"))
        }
    }

    @Test
    fun theMenuOpensRightBelowItsButton() {
        draw()
        tap(node("Layout: Cards"))

        val button = bounds("Layout: Cards")
        val firstChoice = bounds("Cards")
        assertTrue(firstChoice.top in button.bottom..button.bottom + 24f, "$button $firstChoice")
        assertTrue(firstChoice.left < button.left && firstChoice.right in button.center.x..button.right)
    }

    @Test
    fun theButtonIsHiddenWithoutHabits() {
        habits = emptyList()
        draw()

        assertTrue(nodes().none { node -> node.names().any { it.startsWith("Layout") } })
    }

    private fun choices() = nodes().filter { SemanticsProperties.Selected in it.config }.flatMap { it.names() }

    private fun bounds(name: String): Rect = node(name).let { Rect(it.positionOnScreen, it.boundsInRoot.size) }

    private fun node(name: String): SemanticsNode =
        nodes().first { name in it.names() && SemanticsActions.OnClick in it.config }

    private fun tap(node: SemanticsNode) {
        assertTrue(assertNotNull(node.config[SemanticsActions.OnClick].action).invoke())
        draw()
    }

    private fun nodes(): List<SemanticsNode> =
        scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun SemanticsNode.names(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    private fun draw() =
        repeat(30) {
            time += FRAME_NANOS
            scene.render(time).close()
        }
}
