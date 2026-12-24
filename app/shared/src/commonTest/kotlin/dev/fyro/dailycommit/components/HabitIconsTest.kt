package dev.fyro.dailycommit.components

import dev.fyro.dailycommit.model.HabitIcon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HabitIconsTest {
    @Test
    fun showingAnIconDoesNotParseTheOthers() {
        val vectors = lazyHabitIconVectors()
        assertTrue(vectors.values.none { it.isInitialized() })

        assertTrue(
            vectors
                .getValue(HabitIcon.TERMINAL)
                .value.root.size > 0,
        )

        assertEquals(setOf(HabitIcon.TERMINAL), vectors.filterValues { it.isInitialized() }.keys)
    }
}
