package dev.fyro.dailycommit.today

import kotlin.test.Test
import kotlin.test.assertEquals

class HabitListIndexTest {
    @Test
    fun followsHeaderOffset() {
        assertEquals(listOf(0, 1, 2, 3), indexes(TodayLayoutMode.CARDS))
        assertEquals(listOf(0, 2, 3, 4), indexes(TodayLayoutMode.WEEK))
        assertEquals(listOf(0, 1, 2, 3), indexes(TodayLayoutMode.COMPACT))
    }

    private fun indexes(layoutMode: TodayLayoutMode) =
        (0..3).map { habitListIndex(position = it, layoutMode = layoutMode) }
}
