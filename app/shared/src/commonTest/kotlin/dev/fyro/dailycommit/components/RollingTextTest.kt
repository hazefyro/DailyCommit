package dev.fyro.dailycommit.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RollingTextTest {
    @Test
    fun comparesNumbersAndNotText() {
        assertTrue(compareNumbers("10d", "9d") > 0)
        assertTrue(compareNumbers("0w", "3w") < 0)
        assertTrue(compareNumbers("2.5 / 8", "2.25 / 8") > 0)
    }

    @Test
    fun usesTheFirstNumberThatDiffers() {
        assertTrue(compareNumbers("3 / 5", "3 / 4") > 0)
        assertTrue(compareNumbers("2 / 5", "3 / 4") < 0)
    }

    @Test
    fun hasNoDirectionWithoutADifferentNumber() {
        assertEquals(0, compareNumbers("Done", "Not yet"))
        assertEquals(0, compareNumbers("3 times", "3 times"))
    }
}
