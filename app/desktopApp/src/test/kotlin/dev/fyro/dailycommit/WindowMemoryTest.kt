package dev.fyro.dailycommit

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import dev.fyro.dailycommit.settings.InMemorySettingsStorage
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class WindowMemoryTest {
    private val main = Rectangle(0, 25, 1500, 900)
    private val second = Rectangle(1500, 0, 1920, 1080)
    private val storage = InMemorySettingsStorage()

    private fun open(vararg screens: Rectangle = arrayOf(main, second)) = WindowMemory(storage, screens.toList())

    private fun WindowMemory.move(
        bounds: Rectangle,
        placement: WindowPlacement = WindowPlacement.Floating,
    ) {
        state.placement = placement
        state.position = WindowPosition(bounds.x.dp, bounds.y.dp)
        state.size = DpSize(bounds.width.dp, bounds.height.dp)
        save()
    }

    private fun WindowMemory.assertAt(bounds: Rectangle) {
        assertEquals(WindowPosition(bounds.x.dp, bounds.y.dp), state.position)
        assertEquals(DpSize(bounds.width.dp, bounds.height.dp), state.size)
    }

    @Test
    fun firstWindowIsInTheMiddle() {
        val state = open().state

        assertFalse(state.position.isSpecified)
        assertEquals(DpSize(1040.dp, 760.dp), state.size)
        assertEquals(DpSize(1000.dp, 600.dp), open(Rectangle(0, 0, 1000, 600)).state.size)
    }

    @Test
    fun opensWhereItWasClosed() {
        val bounds = Rectangle(1700, 100, 800, 700)
        open().move(bounds)

        open().assertAt(bounds)
    }

    @Test
    fun returnsToTheOldSizeAfterItWasMaximized() {
        val bounds = Rectangle(100, 100, 800, 700)
        for (placement in listOf(WindowPlacement.Maximized, WindowPlacement.Fullscreen)) {
            open().run {
                move(bounds)
                move(main, placement)
            }

            val reopened = open()
            assertEquals(placement, reopened.state.placement)
            reopened.assertAt(bounds)
        }
    }

    @Test
    fun staysOnTheScreenWhereItWasMaximized() {
        open().run {
            move(Rectangle(100, 100, 800, 700))
            move(second, WindowPlacement.Maximized)
        }

        open().assertAt(Rectangle(2060, 190, 800, 700))
    }

    @Test
    fun movesToTheMainScreenWhenItsScreenIsGone() {
        open().move(Rectangle(1700, 100, 800, 700))

        open(main).assertAt(Rectangle(350, 125, 800, 700))
    }

    @Test
    fun staysWhenOnlyItsTopEdgeCanBeReached() {
        val partlyOutside = Rectangle(1300, 700, 800, 700)
        assertEquals(partlyOutside, partlyOutside.fitTo(listOf(main)))

        for (unreachable in listOf(Rectangle(1450, 100, 800, 700), Rectangle(100, 0, 800, 700))) {
            assertEquals(Rectangle(350, 125, 800, 700), unreachable.fitTo(listOf(main)))
        }
    }

    @Test
    fun isNeverLargerThanTheScreen() {
        assertEquals(Rectangle(0, 25, 1500, 900), Rectangle(0, 25, 1900, 1000).fitTo(listOf(main)))
    }

    @Test
    fun minimizedWindowKeepsItsLastPlace() {
        val bounds = Rectangle(100, 100, 800, 700)
        open().run {
            move(bounds)
            state.isMinimized = true
            move(Rectangle(-32_000, -32_000, 160, 28))
        }

        open().assertAt(bounds)
    }

    @Test
    fun damagedValuesAreIgnored() {
        val damaged =
            listOf("", "1,2,3", "1,2,3,4,Tiled", "a,2,3,4,Floating", "1,2,0,4,Floating", "1,2,3,4,5,Floating")
        for (text in damaged) {
            assertNull(SavedWindow.decode(text), text)
        }
    }
}
