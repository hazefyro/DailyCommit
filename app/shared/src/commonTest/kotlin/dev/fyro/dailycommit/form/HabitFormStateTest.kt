package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.text.TextRange
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class HabitFormStateTest {
    @Test
    fun typedTextAndOtherChoicesShareOneDraft() {
        val state = HabitFormState(HabitDraft())

        state.name.setTextAndPlaceCursorAtEnd("Water")
        state.draft = state.draft.withType(HabitType.COUNT)
        state.target.setTextAndPlaceCursorAtEnd("8")
        state.draft = state.draft.increaseTarget().copy(icon = HabitIcon.DROPLET)

        assertEquals("9", state.target.text.toString())
        assertEquals(
            HabitDraft(name = "Water", type = HabitType.COUNT, targetText = "9", icon = HabitIcon.DROPLET),
            state.draft,
        )
    }

    @Test
    fun choicesDoNotMoveTheCursor() {
        val state = HabitFormState(HabitDraft(name = "Water"))
        state.name.edit { selection = TextRange(2) }

        state.draft = state.draft.copy(frequencyChoice = FrequencyChoice.NONE)

        assertEquals(TextRange(2), state.name.selection)
    }

    @Test
    fun savedStateIsRestored() {
        val state = HabitFormState(HabitDraft())
        state.name.setTextAndPlaceCursorAtEnd("Water")
        state.draft = state.draft.copy(frequencyChoice = FrequencyChoice.WEEKLY, weeklyTimes = 5)

        val saved = with(HabitFormState.Saver) { SaverScope { true }.save(state) }

        assertEquals(state.draft, HabitFormState.Saver.restore(assertNotNull(saved))?.draft)
    }
}
