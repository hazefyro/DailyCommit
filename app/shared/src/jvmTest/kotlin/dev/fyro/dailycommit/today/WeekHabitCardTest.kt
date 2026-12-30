package dev.fyro.dailycommit.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.EventThreadRunner
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.coroutines.Dispatchers
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(EventThreadRunner::class)
class WeekHabitCardTest {
    @Test
    fun completingAndUndoingTheFirstWeekKeepsDaysInPlace() {
        for (width in listOf(328, 380, 920)) {
            for (type in HabitType.entries) {
                checkCard(width, type)
            }
        }
    }

    private fun checkCard(
        width: Int,
        type: HabitType,
    ) {
        val habit = Habit(name = "Read", frequency = HabitFrequency.Weekly(3), type = type)
        val before = todayItem(habit, 21, 22)
        val after = todayItem(habit, 21, 22, 23)
        var item by mutableStateOf(before)
        val scene =
            ImageComposeScene(width, 300, Density(1f), Dispatchers.Unconfined) {
                DailyCommitTheme(darkTheme = width != 328, wide = width > 600) {
                    WeekHabitCard(item, {}, {}, {})
                }
            }
        var time = 0L

        fun settle() {
            repeat(4) {
                time += 350_000_000L
                scene.render(time).close()
            }
        }

        fun nodes() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

        fun marked() = nodes().any { it.config.getOrNull(SemanticsProperties.StateDescription) == "Week complete" }

        fun dayBounds() =
            nodes()
                .filter { node ->
                    val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription)
                    descriptions.orEmpty().any { it.startsWith("Read, ") }
                }.map { it.boundsInRoot }

        try {
            settle()
            val original = dayBounds()
            assertEquals(7, original.size)
            assertFalse(marked())
            item = after
            settle()
            assertTrue(marked())
            assertEquals(original, dayBounds(), "$width $type")
            item = before
            settle()
            assertFalse(marked())
            assertEquals(original, dayBounds())
        } finally {
            scene.close()
        }
    }
}
