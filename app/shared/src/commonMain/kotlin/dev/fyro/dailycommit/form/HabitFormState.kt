package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Editable state of the form. Text lives in the field states, everything else in the draft. */
@Stable
internal class HabitFormState(
    initialDraft: HabitDraft,
) {
    val name = TextFieldState(initialDraft.name)
    val description = TextFieldState(initialDraft.description)
    val target = TextFieldState(initialDraft.targetText)
    val unit = TextFieldState(initialDraft.unit)
    private var choices by mutableStateOf(initialDraft)

    var draft: HabitDraft
        get() =
            choices.copy(
                name = name.text.toString(),
                description = description.text.toString(),
                targetText = target.text.toString(),
                unit = unit.text.toString(),
            )
        set(value) {
            choices = value
            name.update(value.name)
            description.update(value.description)
            target.update(value.targetText)
            unit.update(value.unit)
        }

    companion object {
        val Saver: Saver<HabitFormState, Any> =
            Saver(
                save = { state -> with(HabitDraft.Saver) { save(state.draft) } },
                restore = { saved -> HabitDraft.Saver.restore(saved)?.let(::HabitFormState) },
            )
    }
}

/** Leaves the cursor alone when the text stays the same. */
private fun TextFieldState.update(value: String) {
    if (text.toString() != value) setTextAndPlaceCursorAtEnd(value)
}

@Composable
internal fun rememberHabitFormState(initialDraft: HabitDraft): HabitFormState =
    rememberSaveable(saver = HabitFormState.Saver) { HabitFormState(initialDraft) }
