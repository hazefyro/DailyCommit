package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.SaverScope
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppearanceChoiceTest {
    @Test
    fun everythingThatWasPickedIsSaved() {
        val choice = AppearanceChoice(HabitIcon.TERMINAL, HabitColor.EMERALD)
        choice.pickIcon(HabitIcon.BOOK_OPEN)
        choice.color = HabitColor.SKY
        choice.category = HabitIconCategory.entries.last()
        choice.isSearching = true
        choice.query.setTextAndPlaceCursorAtEnd("book")

        val restored = assertNotNull(saveAndRestore(choice))

        assertEquals(HabitIcon.BOOK_OPEN, restored.icon)
        assertEquals(HabitColor.SKY, restored.color)
        assertTrue(restored.isIconPicked)
        assertEquals(HabitIconCategory.entries.last(), restored.category)
        assertTrue(restored.isSearching)
        assertEquals("book", restored.query.text.toString())
    }

    @Test
    fun anUntouchedChoiceStaysUntouched() {
        val restored = assertNotNull(saveAndRestore(AppearanceChoice(HabitIcon.TERMINAL, HabitColor.EMERALD)))

        assertFalse(restored.isIconPicked)
        assertNull(restored.category)
        assertFalse(restored.isSearching)
    }

    @Test
    fun aClosedStepSavesNothing() = assertNull(saveAndRestore(null))

    private fun saveAndRestore(choice: AppearanceChoice?): AppearanceChoice? {
        val saved = with(AppearanceChoice.Saver) { SaverScope { true }.save(choice) }
        return saved?.let(AppearanceChoice.Saver::restore)
    }
}
