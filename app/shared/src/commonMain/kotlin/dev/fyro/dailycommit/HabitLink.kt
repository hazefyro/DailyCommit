package dev.fyro.dailycommit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.fyro.dailycommit.details.HabitDetailsViewModel
import dev.fyro.dailycommit.entry.DayEntryViewModel
import dev.fyro.dailycommit.form.HabitEditorViewModel
import dev.fyro.dailycommit.today.TodayViewModel
import dev.fyro.dailycommit.today.currentSystemDate
import kotlin.uuid.Uuid

/** What a tap on a reminder or a widget opens in the app. */
data class HabitLink(
    val habitId: Uuid,
    val page: HabitLinkPage = HabitLinkPage.DETAILS,
)

enum class HabitLinkPage {
    DETAILS,

    /** Asks for an amount to add today. */
    NEW_ENTRY,

    /** Everything that was logged today. */
    TODAY,
}

/** Calls [onOpen] once for a [link]. */
@Composable
internal fun OpenHabitEffect(
    link: HabitLink?,
    onOpen: (HabitLink) -> Unit,
) {
    LaunchedEffect(link) {
        if (link != null) onOpen(link)
    }
}

/** Closes what belongs to other habits. An entry opens over Today, because that is where its button is. */
internal fun openHabit(
    link: HabitLink,
    today: TodayViewModel,
    details: HabitDetailsViewModel,
    editor: HabitEditorViewModel,
    dayEntry: DayEntryViewModel,
) {
    dayEntry.dismiss()
    today.dismissCommitDialog()
    editor.showOnly(link.habitId)
    if (link.page != HabitLinkPage.DETAILS) {
        editor.cancel()
        details.close()
    }
    when (link.page) {
        HabitLinkPage.DETAILS -> details.open(link.habitId)
        HabitLinkPage.NEW_ENTRY -> today.openEntry(link.habitId)
        HabitLinkPage.TODAY -> dayEntry.open(link.habitId, currentSystemDate())
    }
}
