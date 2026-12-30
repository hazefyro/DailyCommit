package dev.fyro.dailycommit

import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.today.currentSystemDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FRAME_NANOS = 16_000_000L
private const val MAX_FRAMES = 600

/** Counts how often the cards of Today are composed again, because it is easy to break without seeing it. */
@OptIn(ExperimentalCoroutinesApi::class, InternalComposeTracingApi::class)
@RunWith(EventThreadRunner::class)
class RecompositionTest {
    private val habits = List(4) { Habit(name = "Habit $it", sortOrder = it) }
    private val repository = InMemoryHabitRepository(initialHabits = habits)
    private val composed = mutableListOf<String>()
    private val scene by lazy {
        ImageComposeScene(width = 400, height = 900, density = Density(1f)) { App(repository) }
    }
    private var time = 0L

    init {
        Dispatchers.setMain(Dispatchers.Unconfined)
        Composer.setTracer(
            object : CompositionTracer {
                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) {
                    composed += info.substringBefore(" (").substringAfterLast('.')
                }

                override fun traceEventEnd() = Unit

                override fun isTraceInProgress() = true
            },
        )
        // The first data comes from another thread.
        drawUntil { composedCards() >= habits.size }
        draw(frames = 30)
    }

    @AfterTest
    fun close() {
        Composer.setTracer(null)
        scene.close()
        Dispatchers.resetMain()
    }

    @Test
    fun checkingOffAHabitComposesOnlyItsCard() {
        composed.clear()
        runBlocking { repository.toggleBooleanCompletion(habits[1].id, currentSystemDate()) }
        drawUntil { composedCards() > 0 }
        draw(frames = 30)

        assertEquals(1, composedCards())
    }

    @Test
    fun draggingDoesNotComposeTheCardOnEveryFrame() {
        val card = Offset(100f, 260f)
        scene.sendPointerEvent(PointerEventType.Press, card)
        composed.clear()
        // A long press starts the drag, which gives the card a different color.
        drawUntil { composedCards() > 0 }
        for (step in 1..5) scene.sendPointerEvent(PointerEventType.Move, card + Offset(0f, step * 2f))
        draw(frames = 30)
        composed.clear()
        for (step in 6..20) {
            scene.sendPointerEvent(PointerEventType.Move, card + Offset(0f, step * 2f))
            draw(frames = 1)
        }
        scene.sendPointerEvent(PointerEventType.Release, card)

        assertEquals(0, composedCards())
    }

    private fun composedCards() = composed.count { it == "HabitCard" }

    private fun drawUntil(isDone: () -> Boolean) {
        var frames = 0
        while (!isDone()) {
            assertTrue(frames++ < MAX_FRAMES, "Composed so far: $composed")
            draw(frames = 1)
        }
    }

    /** In real time, because the pointer input measures a long press with it. */
    private fun draw(frames: Int) =
        repeat(frames) {
            Thread.sleep(FRAME_NANOS / 1_000_000)
            time += FRAME_NANOS
            scene.render(time).close()
        }
}
