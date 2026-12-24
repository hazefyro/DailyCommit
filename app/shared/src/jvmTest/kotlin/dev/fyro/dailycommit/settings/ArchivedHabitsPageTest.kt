package dev.fyro.dailycommit.settings

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.text.assertText
import kotlinx.datetime.LocalDate
import kotlin.test.Test

class ArchivedHabitsPageTest {
    @Test
    fun yearShowsOnlyWhenItIsNotTheCurrentOne() {
        val habit = Habit(name = "Walk")

        assertText(
            "Since Dec 12",
            formatArchivedSince(ArchivedHabitItem(habit, LocalDate(2026, 12, 12), isArchivedThisYear = true)),
        )
        assertText(
            "Since Oct 3, 2025",
            formatArchivedSince(ArchivedHabitItem(habit, LocalDate(2025, 10, 3), isArchivedThisYear = false)),
        )
    }
}
