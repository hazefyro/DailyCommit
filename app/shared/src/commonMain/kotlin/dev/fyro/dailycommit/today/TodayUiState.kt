package dev.fyro.dailycommit.today

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.components.DAYS_IN_WEEK
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.domain.StreakUnit
import dev.fyro.dailycommit.domain.isCountGoalMet
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate

enum class TodayLayoutMode {
    CARDS,
    WEEK,
    COMPACT,
}

/** What went wrong with the last action of the user. */
enum class TodayError {
    ENTRY_NOT_SAVED,
}

@Immutable
data class CommitDialogTarget(
    val habit: Habit,
    val date: LocalDate,
    val currentTotal: Fixed = Fixed.ZERO,
    val error: TodayError? = null,
)

@Immutable
data class TodayHabitItem(
    val habit: Habit,
    val totals: DailyTotals,
    val todayTotal: Fixed,
    val isCompletedToday: Boolean,
    val streak: HabitStreak?,
    val weekDays: List<HabitDayState>,
    val completedThisWeek: Int,
    val completedThisMonth: Int,
) {
    /** False when the action clears a check-in, opens the day or asks for an amount first. */
    val quickActionSavesEntry: Boolean get() = habit.type != HabitType.MEASURABLE && !isActionDone

    /** The Monday to Sunday row in Week, independent of the running streak. */
    val isWeekComplete: Boolean
        get() =
            when (val frequency = habit.frequency) {
                HabitFrequency.Daily -> weekDays.count { it.status == DayStatus.COMPLETE } == DAYS_IN_WEEK
                is HabitFrequency.Weekly -> completedThisWeek >= frequency.times
                HabitFrequency.None -> false
            }

    /** Today completes 7, 14, 21 and so on days in a row of a daily habit. */
    val isFullStreakWeek: Boolean
        get() = isCompletedToday && streak?.unit == StreakUnit.DAYS && streak.current % DAYS_IN_WEEK == 0

    /** A count that reached its target. Its quick action opens the day instead of adding one more. */
    val isCountGoalMet: Boolean get() = habit.isCountGoalMet(todayTotal)

    /** Whether the quick action says that the habit is done. An amount can always be logged again. */
    val isActionDone: Boolean
        get() =
            when (habit.type) {
                HabitType.BOOLEAN -> isCompletedToday
                HabitType.COUNT -> isCountGoalMet
                HabitType.MEASURABLE -> false
            }
}

@Immutable
data class TodayUiState(
    val today: LocalDate,
    val weekDates: List<LocalDate>,
    val habits: List<TodayHabitItem>,
    val summary: DailySummary,
    val layoutMode: TodayLayoutMode = TodayLayoutMode.CARDS,
    val isCreateDialogOpen: Boolean = false,
    /** The color that the form for a new habit starts with. */
    val newHabitColor: HabitColor = HabitColor.EMERALD,
    val commitDialogTarget: CommitDialogTarget? = null,
    val error: TodayError? = null,
    /** True until the repository delivers its first data. */
    val isLoading: Boolean = false,
) {
    val isEmpty: Boolean
        get() = !isLoading && habits.isEmpty()
}
