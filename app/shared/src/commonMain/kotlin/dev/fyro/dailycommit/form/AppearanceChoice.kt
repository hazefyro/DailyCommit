package dev.fyro.dailycommit.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory

/** What the user picks in the appearance step, until Done moves it to the draft. */
@Stable
internal class AppearanceChoice(
    icon: HabitIcon,
    color: HabitColor,
    isIconPicked: Boolean = false,
    category: HabitIconCategory? = null,
    isSearching: Boolean = false,
    query: String = "",
) {
    var icon by mutableStateOf(icon)
        private set
    var color by mutableStateOf(color)

    /** False while the icon is only the one that the draft had. */
    var isIconPicked by mutableStateOf(isIconPicked)
        private set

    /** Null shows the popular icons. */
    var category by mutableStateOf(category)
    var isSearching by mutableStateOf(isSearching)
    val query = TextFieldState(query)

    fun pickIcon(icon: HabitIcon) {
        this.icon = icon
        isIconPicked = true
    }

    companion object {
        /** Saves nothing for null, when the step is closed. */
        val Saver: Saver<AppearanceChoice?, Any> =
            Saver(
                save = { choice ->
                    choice?.run {
                        arrayListOf(
                            icon.name,
                            color.name,
                            isIconPicked.toString(),
                            category?.name.orEmpty(),
                            isSearching.toString(),
                            query.text.toString(),
                        )
                    }
                },
                restore = { saved ->
                    val values = (saved as List<*>).map { it as String }
                    AppearanceChoice(
                        icon = HabitIcon.valueOf(values[0]),
                        color = HabitColor.valueOf(values[1]),
                        isIconPicked = values[2].toBoolean(),
                        category = HabitIconCategory.entries.firstOrNull { it.name == values[3] },
                        isSearching = values[4].toBoolean(),
                        query = values[5],
                    )
                },
            )
    }
}
