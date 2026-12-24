package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.text.TextRange
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory
import dev.fyro.dailycommit.model.HabitIconSearch
import dev.fyro.dailycommit.model.HabitType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HabitFormStateTest {
    private val search =
        HabitIconSearch(
            names = HabitIcon.entries.associateWith { it.lucideName },
            categoryNames = HabitIconCategory.entries.associateWith { it.name },
        )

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
    fun typingNameSuggestsIconUntilUserChoosesOne() {
        val state = HabitFormState(HabitDraft()).apply { iconSearch = search }
        assertEquals(HabitIcon.TERMINAL, state.draft.icon)

        state.name.setTextAndPlaceCursorAtEnd("Morning run")
        assertEquals(HabitIcon.FOOTPRINTS, state.draft.icon)
        assertFalse(state.hasChosenIcon)

        // Changing non-icon choices keeps live suggestions active.
        state.draft = state.draft.withType(HabitType.MEASURABLE)
        state.chooseAppearance(icon = state.draft.icon, color = HabitColor.FLAME, iconChosen = false)
        assertFalse(state.hasChosenIcon)
        assertEquals(HabitColor.FLAME, state.draft.color)

        state.name.setTextAndPlaceCursorAtEnd("Drink water")
        assertEquals(HabitIcon.DROPLET, state.draft.icon)

        // Clearing back to an unmatched name restores the default icon.
        state.name.setTextAndPlaceCursorAtEnd("")
        assertEquals(HabitIcon.TERMINAL, state.draft.icon)
    }

    @Test
    fun nameTypedBeforeTheIconNamesLoadGetsItsIconAfterwards() {
        val state = HabitFormState(HabitDraft())
        state.name.setTextAndPlaceCursorAtEnd("Drink water")
        assertEquals(HabitIcon.TERMINAL, state.draft.icon)

        state.iconSearch = search

        assertEquals(HabitIcon.DROPLET, state.draft.icon)
    }

    @Test
    fun choosingIconBeforeTypingPreventsAutoSuggestionOverride() {
        val state = HabitFormState(HabitDraft()).apply { iconSearch = search }

        state.chooseAppearance(icon = HabitIcon.MOON, color = HabitColor.COBALT, iconChosen = true)
        assertTrue(state.hasChosenIcon)

        state.name.setTextAndPlaceCursorAtEnd("Morning run")
        assertEquals(HabitIcon.MOON, state.draft.icon)
        assertEquals(HabitColor.COBALT, state.draft.color)
    }

    @Test
    fun existingHabitKeepsItsIconWhenRenamed() {
        val state =
            HabitFormState(
                initialDraft = HabitDraft(name = "Stretch", icon = HabitIcon.ACTIVITY),
                hasChosenIcon = true,
            ).apply { iconSearch = search }

        state.name.setTextAndPlaceCursorAtEnd("Drink water")
        assertEquals(HabitIcon.ACTIVITY, state.draft.icon)
    }

    @Test
    fun savedStateIsRestored() {
        val state = HabitFormState(HabitDraft(color = HabitColor.CORAL))
        state.name.setTextAndPlaceCursorAtEnd("Water")
        state.draft = state.draft.copy(frequencyChoice = FrequencyChoice.WEEKLY, weeklyTimes = 5)

        val saved = with(HabitFormState.Saver) { SaverScope { true }.save(state) }
        val restored = assertNotNull(HabitFormState.Saver.restore(assertNotNull(saved)))

        assertEquals(state.draft, restored.draft)
        assertFalse(restored.hasChosenIcon)
        restored.iconSearch = search
        restored.name.setTextAndPlaceCursorAtEnd("Morning run")
        assertEquals(HabitIcon.FOOTPRINTS, restored.draft.icon)

        val chosenState = HabitFormState(HabitDraft())
        chosenState.chooseAppearance(icon = HabitIcon.MOON, color = HabitColor.SAGE, iconChosen = true)
        val savedChosen = with(HabitFormState.Saver) { SaverScope { true }.save(chosenState) }
        val restoredChosen = assertNotNull(HabitFormState.Saver.restore(assertNotNull(savedChosen)))

        assertTrue(restoredChosen.hasChosenIcon)
        restoredChosen.iconSearch = search
        restoredChosen.name.setTextAndPlaceCursorAtEnd("Morning run")
        assertEquals(HabitIcon.MOON, restoredChosen.draft.icon)
    }
}
