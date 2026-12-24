package dev.fyro.dailycommit.components

import dev.fyro.dailycommit.model.HabitIcon
import kotlin.test.Test
import kotlin.test.assertTrue

class HabitIconsTest {
    @Test
    fun showingAnIconDoesNotParseTheOthers() {
        for (icon in HabitIcon.entries) {
            val others = habitIconVectors - icon
            val parsedBefore = others.count { it.value.isInitialized() }

            icon.toImageVector()

            assertTrue(habitIconVectors.getValue(icon).isInitialized())
            assertTrue(others.count { it.value.isInitialized() } == parsedBefore, "$icon parsed other icons")
        }
    }
}
