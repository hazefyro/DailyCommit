package dev.fyro.dailycommit.components

import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.text.assertText
import dev.fyro.dailycommit.text.plainText
import kotlin.test.Test
import kotlin.test.assertNull

class HabitCardTextTest {
    @Test
    fun countQuickActionProvidesAccessibleIncrementNameWithoutOverridingCustomLabels() {
        assertText("1", defaultActionLabel(HabitType.COUNT, isDone = false))
        assertText("Done", defaultActionLabel(HabitType.COUNT, isDone = true))
        assertText(
            "Add 1",
            defaultActionContentDescription(HabitType.COUNT, commitButtonLabel = null, isDone = false),
        )
        assertText(
            "Done, open today's entry",
            defaultActionContentDescription(HabitType.COUNT, commitButtonLabel = null, isDone = true),
        )
        assertNull(
            defaultActionContentDescription(
                HabitType.COUNT,
                commitButtonLabel = plainText("Add glass"),
                isDone = false,
            ),
        )
        assertNull(defaultActionContentDescription(HabitType.BOOLEAN, commitButtonLabel = null, isDone = false))
        assertNull(defaultActionContentDescription(HabitType.MEASURABLE, commitButtonLabel = null, isDone = false))
    }
}
