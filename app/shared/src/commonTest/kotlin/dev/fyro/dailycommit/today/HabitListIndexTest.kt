package dev.fyro.dailycommit.today

import kotlin.test.Test
import kotlin.test.assertEquals

class HabitListIndexTest {
    @Test
    fun followsColumnsAndHeader() {
        assertEquals(listOf(0, 1, 2, 3), indexes(TodayLayoutMode.CARDS, isWide = false))
        assertEquals(listOf(0, 0, 1, 1), indexes(TodayLayoutMode.CARDS, isWide = true))
        assertEquals(listOf(0, 2, 3, 4), indexes(TodayLayoutMode.WEEK, isWide = false))
        assertEquals(listOf(0, 1, 2, 3), indexes(TodayLayoutMode.COMPACT, isWide = true))
    }

    private fun indexes(
        layoutMode: TodayLayoutMode,
        isWide: Boolean,
    ) = (0..3).map { habitListIndex(position = it, layoutMode = layoutMode, isWide = isWide) }
}
