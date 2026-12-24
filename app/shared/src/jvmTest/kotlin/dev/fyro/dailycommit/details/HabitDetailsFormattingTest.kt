package dev.fyro.dailycommit.details

import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.text.assertText
import dev.fyro.dailycommit.text.read
import dev.fyro.dailycommit.text.uiText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitDetailsFormattingTest {
    private val commit = Habit(name = "Commit")
    private val water =
        Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), unit = "glasses")

    @Test
    fun targetNamesAmountAndFrequency() {
        val weekly = HabitFrequency.Weekly(times = 3)
        assertText("Every day", formatHabitTarget(commit))
        assertText("3 times a week", formatHabitTarget(commit.copy(frequency = weekly)))
        assertText("Once a week", formatHabitTarget(commit.copy(frequency = HabitFrequency.Weekly(times = 1))))
        assertText("Any day", formatHabitTarget(commit.copy(frequency = HabitFrequency.None)))
        assertText("8 glasses a day", formatHabitTarget(water))
        assertText("8 a day", formatHabitTarget(water.copy(unit = null)))
        assertText("8 glasses, 3 times a week", formatHabitTarget(water.copy(frequency = weekly)))
        assertText("8 glasses, any day", formatHabitTarget(water.copy(frequency = HabitFrequency.None)))
        assertText("Every day", formatHabitTarget(water.copy(targetValue = Fixed.ZERO)))
    }

    @Test
    fun statsFollowFrequency() {
        assertEquals(
            listOf("Today: 5 / 8", "Streak: 5d", "Best: 12d"),
            stats(state(water, todayTotal = Fixed.of(5), streak = HabitStreak(5, 12))),
        )
        assertEquals(
            listOf("Today: Done", "This week: 1 / 3", "Streak: 2w", "Best: 4w"),
            stats(
                state(
                    commit.copy(frequency = HabitFrequency.Weekly(times = 3)),
                    isCompletedToday = true,
                    streak = HabitStreak(2, 4, StreakUnit.WEEKS),
                ),
            ),
        )
        assertEquals(
            listOf("Today: Not yet", "This month: 4 times"),
            stats(state(commit.copy(frequency = HabitFrequency.None), completedThisMonth = 4)),
        )
    }

    @Test
    fun todayHasUnitOnlyWhenTheTargetDoesNotShowIt() {
        val noTarget = water.copy(targetValue = Fixed.ZERO)
        assertEquals("Today: 5 glasses", stats(state(noTarget, todayTotal = Fixed.of(5))).first())
        assertEquals("Today: 5", stats(state(noTarget.copy(unit = null), todayTotal = Fixed.of(5))).first())
    }

    @Test
    fun dayDescriptionHasDateAndState() {
        val day =
            HabitDayState(
                date = LocalDate(2026, 12, 21),
                total = Fixed.of(5),
                progress = 0.6,
                status = DayStatus.PARTIAL,
                isToday = true,
            )
        assertText("Today, Monday, December 21, partial, 5", formatDayDescription(day))
        assertText(
            "Monday, December 21, missed",
            formatDayDescription(day.copy(status = DayStatus.MISSED, isToday = false)),
        )
    }

    private fun stats(state: HabitDetailsUiState) =
        habitStats(state).map { "${uiText(it.kind.label).read()}: ${it.value.read()}" }

    private fun state(
        habit: Habit,
        todayTotal: Fixed = Fixed.ZERO,
        isCompletedToday: Boolean = false,
        streak: HabitStreak? = null,
        completedThisMonth: Int = 0,
    ) = HabitDetailsUiState(
        habit = habit,
        todayTotal = todayTotal,
        isCompletedToday = isCompletedToday,
        streak = streak,
        completedThisWeek = 1,
        completedThisMonth = completedThisMonth,
        month = YearMonth(2026, 12),
        days = emptyList(),
        canShowNextMonth = false,
        statistics = null,
    )
}
