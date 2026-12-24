package dev.fyro.dailycommit.details

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.domain.HabitDayState
import dev.fyro.dailycommit.domain.HabitStatistics
import dev.fyro.dailycommit.domain.HabitStreak
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import kotlinx.datetime.YearMonth

@Immutable
data class HabitDetailsUiState(
    val habit: Habit,
    val todayTotal: Fixed,
    val isCompletedToday: Boolean,
    /** Null for a habit without a goal. */
    val streak: HabitStreak?,
    val completedThisWeek: Int,
    val completedThisMonth: Int,
    /** The month shown in the calendar, which can differ from the current one. */
    val month: YearMonth,
    val days: List<HabitDayState>,
    val canShowNextMonth: Boolean,
    /** Null for a habit without any entry. */
    val statistics: HabitStatistics?,
)
