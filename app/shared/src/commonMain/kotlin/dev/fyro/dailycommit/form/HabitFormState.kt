package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconSearch
import dev.fyro.dailycommit.text.loadHabitIconSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.rememberResourceEnvironment

/** Editable state of the form. Text lives in the field states, everything else in the draft. */
@Stable
internal class HabitFormState(
    initialDraft: HabitDraft,
    hasChosenIcon: Boolean = false,
) {
    val name = TextFieldState(initialDraft.name)
    val description = TextFieldState(initialDraft.description)
    val target = TextFieldState(initialDraft.targetText)
    val unit = TextFieldState(initialDraft.unit)
    private var choices by mutableStateOf(initialDraft)
    var hasChosenIcon by mutableStateOf(hasChosenIcon)
        private set

    /** Suggests icons for the typed name. Null until the names of the icons are loaded. */
    var iconSearch by mutableStateOf<HabitIconSearch?>(null)

    var draft: HabitDraft
        get() {
            val currentName = name.text.toString()
            return choices.copy(
                name = currentName,
                description = description.text.toString(),
                targetText = target.text.toString(),
                unit = unit.text.toString(),
                icon = resolvedIcon(currentName),
            )
        }
        set(value) {
            val currentIcon = resolvedIcon(name.text.toString())
            if (value.icon != currentIcon) {
                hasChosenIcon = true
                choices = value
            } else {
                choices = value.copy(icon = choices.icon)
            }
            name.update(value.name)
            description.update(value.description)
            target.update(value.targetText)
            unit.update(value.unit)
        }

    /**
     * Applies icon and color from the appearance picker.
     *
     * Only marks the icon as explicitly chosen when the user picked one, so changing only the color
     * keeps live name-based icon suggestions active.
     */
    fun chooseAppearance(
        icon: HabitIcon,
        color: HabitColor,
        iconChosen: Boolean,
    ) {
        if (iconChosen) {
            hasChosenIcon = true
            choices = choices.copy(icon = icon, color = color)
        } else {
            choices = choices.copy(color = color)
        }
    }

    private fun resolvedIcon(currentName: String): HabitIcon =
        if (hasChosenIcon) {
            choices.icon
        } else {
            iconSearch?.suggestForName(currentName) ?: choices.icon
        }

    companion object {
        val Saver: Saver<HabitFormState, Any> =
            listSaver(
                save = { state ->
                    val rawDraft =
                        state.choices.copy(
                            name = state.name.text.toString(),
                            description = state.description.text.toString(),
                            targetText = state.target.text.toString(),
                            unit = state.unit.text.toString(),
                        )
                    HabitDraft.toSavedList(rawDraft) + state.hasChosenIcon.toString()
                },
                restore = { values ->
                    val draft = HabitDraft.fromSavedList(values.dropLast(1))
                    HabitFormState(draft, hasChosenIcon = values.last().toBoolean())
                },
            )
    }
}

/** Leaves the cursor alone when the text stays the same. */
private fun TextFieldState.update(value: String) {
    if (text.toString() != value) setTextAndPlaceCursorAtEnd(value)
}

@Composable
internal fun rememberHabitFormState(
    initialDraft: HabitDraft,
    hasChosenIcon: Boolean = false,
): HabitFormState {
    val state =
        rememberSaveable(saver = HabitFormState.Saver) {
            HabitFormState(initialDraft, hasChosenIcon = hasChosenIcon)
        }
    val environment = rememberResourceEnvironment()
    LaunchedEffect(state, environment) {
        state.iconSearch = withContext(Dispatchers.Default) { loadHabitIconSearch(environment) }
    }
    return state
}
