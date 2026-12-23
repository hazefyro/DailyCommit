package dev.fyro.dailycommit.today

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate

enum class TodayLayoutMode {
    CARDS,
    WEEK,
    COMPACT,
}

@Immutable
data class CommitDialogTarget(
    val habit: Habit,
    val date: LocalDate,
    val currentTotal: Fixed = Fixed.ZERO,
    val errorMessage: String? = null,
)

@Immutable
data class TodayHabitItem(
    val habit: Habit,
    val completions: List<HabitCompletion>,
    val todayTotal: Fixed,
    val isCompletedToday: Boolean,
    val streak: HabitStreak?,
    val weekDays: List<HabitDayState>,
    /** Days before this one could not have been missed. */
    val trackedSince: LocalDate,
    val completedThisWeek: Int,
    val completedThisMonth: Int,
)

@Immutable
data class TodayUiState(
    val today: LocalDate,
    val weekDates: List<LocalDate>,
    val habits: List<TodayHabitItem>,
    val summary: DailySummary,
    val layoutMode: TodayLayoutMode = TodayLayoutMode.CARDS,
    val isCreateDialogOpen: Boolean = false,
    val commitDialogTarget: CommitDialogTarget? = null,
    val errorMessage: String? = null,
    /** True until the repository delivers its first data. */
    val isLoading: Boolean = false,
) {
    val isEmpty: Boolean
        get() = !isLoading && habits.isEmpty()
}
