package dev.fyro.dailycommit.components

import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.text.assertText
import kotlinx.datetime.LocalDate
import kotlin.test.Test

class HabitHeatmapTextTest {
    @Test
    fun descriptionCountsDaysAndGoalWeeks() {
        val read = Habit(name = "Read")
        val gym = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3))

        assertText("Last 2 weeks: 1 day with an entry", description(read, 18))
        assertText("Last 2 weeks: 5 days with an entry, weekly goal met once", description(gym, 14, 16, 19, 21, 22))
        assertText(
            "Last 2 weeks: 6 days with an entry, weekly goal met 2 times",
            description(gym, 14, 16, 19, 21, 22, 23),
        )
    }

    private fun description(
        habit: Habit,
        vararg days: Int,
    ) = habit
        .heatmap(
            habit.dailyTotals(
                days.map { HabitCompletion(habitId = habit.id, date = LocalDate(2026, 12, it), value = Fixed.ONE) },
            ),
            today = LocalDate(2026, 12, 23),
            weekCount = 2,
        ).description()
}
