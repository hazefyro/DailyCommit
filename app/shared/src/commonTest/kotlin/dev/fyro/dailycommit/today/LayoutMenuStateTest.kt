package dev.fyro.dailycommit.today

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LayoutMenuStateTest {
    private val chosen = mutableListOf<TodayLayoutMode>()
    private val state = LayoutMenuState()

    @Test
    fun choosingALayoutAppliesItAndClosesTheMenu() {
        for (mode in TodayLayoutMode.entries) {
            state.open()
            assertTrue(state.isOpen)

            state.choose(mode, chosen::add)

            assertFalse(state.isOpen)
        }
        assertEquals<List<TodayLayoutMode>>(TodayLayoutMode.entries, chosen)
    }

    @Test
    fun dismissingClosesTheMenuWithoutAChange() {
        state.open()
        state.dismiss()

        assertFalse(state.isOpen)
        assertTrue(chosen.isEmpty())
    }

    @Test
    fun everyLayoutHasItsOwnIconAndName() {
        val modes = TodayLayoutMode.entries
        assertEquals(modes.size, modes.map { it.icon.name }.toSet().size)
        assertEquals(modes.size, modes.map { it.label }.toSet().size)
    }
}
