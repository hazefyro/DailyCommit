package dev.fyro.dailycommit.today

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReorderLogicTest {
    @Test
    fun movedRepositionsItemsAndIgnoresInvalidIndices() {
        val items = listOf("A", "B", "C", "D")

        assertEquals(listOf("B", "C", "A", "D"), items.moved(0, 2))
        assertEquals(listOf("D", "A", "B", "C"), items.moved(3, 0))
        assertEquals(items, items.moved(1, 1))
        assertEquals(items, items.moved(-1, 2))
        assertEquals(items, items.moved(1, 4))
    }

    @Test
    fun findSwapTargetSwapsPastThresholdWithHysteresis() {
        // Unequal heights: slot 0 is 70px tall, slot 1 is 90px tall, 10px gap -> slotDelta = 100px.
        val beforeDown =
            listOf(
                ReorderSlot(index = 0, offset = 0, size = 70),
                ReorderSlot(index = 1, offset = 80, size = 90),
            )
        // Below 60% threshold (60px).
        assertNull(findSwapTarget(beforeDown[0], dragOffset = 59f, visibleSlots = beforeDown))

        // Past 60% threshold (60px).
        val downTarget = findSwapTarget(beforeDown[0], dragOffset = 61f, visibleSlots = beforeDown)
        assertEquals(SwapTarget(targetIndex = 1, slotDelta = 100f), downTarget)

        // After swap, slot 1 (70px) sits at offset 100 and its adjusted offset is 61 - 100 = -39.
        // Because -39 is inside the 20% hysteresis band (-60 < -39 < 0), it does not bounce back.
        val afterDown =
            listOf(
                ReorderSlot(index = 0, offset = 0, size = 90),
                ReorderSlot(index = 1, offset = 100, size = 70),
            )
        assertNull(findSwapTarget(afterDown[1], dragOffset = -39f, visibleSlots = afterDown))

        // Dragging slot 1 up past -60% threshold (-60px) swaps back cleanly.
        val upTarget = findSwapTarget(afterDown[1], dragOffset = -61f, visibleSlots = afterDown)
        assertEquals(SwapTarget(targetIndex = 0, slotDelta = -100f), upTarget)
    }

    @Test
    fun autoScrollStepAcceleratesNearViewportEdges() {
        assertEquals(0f, autoScrollStep(100f, 170f, viewportStart = 0, viewportEnd = 500, 64f, 16f))
        val up = autoScrollStep(32f, 102f, viewportStart = 0, viewportEnd = 500, 64f, 16f)
        assertEquals(-8f, up)
        val maxUp = autoScrollStep(-20f, 50f, viewportStart = 0, viewportEnd = 500, 64f, 16f)
        assertEquals(-16f, maxUp)
        val down = autoScrollStep(414f, 484f, viewportStart = 0, viewportEnd = 500, 64f, 16f)
        assertTrue(down > 0f && down < 16f)
    }

    @Test
    fun findGridSwapTargetTracksTwoColumnCardsWithoutOscillation() {
        val slots =
            listOf(
                GridReorderSlot(index = 0, offsetX = 0, offsetY = 0, width = 400, height = 250),
                GridReorderSlot(index = 1, offsetX = 420, offsetY = 0, width = 400, height = 250),
                GridReorderSlot(index = 2, offsetX = 0, offsetY = 270, width = 400, height = 250),
                GridReorderSlot(index = 3, offsetX = 420, offsetY = 270, width = 400, height = 250),
            )

        // Still inside own cell + gap (center = 410, 125).
        assertNull(findGridSwapTarget(slots[0], dragOffsetX = 210f, dragOffsetY = 0f, visibleSlots = slots))

        // Crosses into column 2 (center = 425, 125).
        assertEquals(
            GridSwapTarget(targetIndex = 1, slotDeltaX = 420f, slotDeltaY = 0f),
            findGridSwapTarget(slots[0], dragOffsetX = 225f, dragOffsetY = 0f, visibleSlots = slots),
        )
        // After swap, slot 1 has adjusted dragOffsetX = 225 - 420 = -195 (center still 425, 125 -> no bounce back).
        assertNull(findGridSwapTarget(slots[1], dragOffsetX = -195f, dragOffsetY = 0f, visibleSlots = slots))

        // Diagonal drag from slot 0 into slot 3 (center = 450, 325).
        assertEquals(
            GridSwapTarget(targetIndex = 3, slotDeltaX = 420f, slotDeltaY = 270f),
            findGridSwapTarget(slots[0], dragOffsetX = 250f, dragOffsetY = 200f, visibleSlots = slots),
        )
    }
}
