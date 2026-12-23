package dev.fyro.dailycommit.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.DayStatus
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.completedDaysInMonth
import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.firstTrackedDate
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.monthOverview
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.today.currentSystemDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth
import kotlin.uuid.Uuid

private data class DetailsSelection(
    val habitId: Uuid,
    /** Null follows the current month, also when a new one starts. */
    val month: YearMonth? = null,
)

/** Kept together, because a new time zone changes the calendar even when the date stays the same. */
private data class LocalDay(
    val date: LocalDate,
    val timeZone: TimeZone,
)

class HabitDetailsViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val timeZoneProvider: () -> TimeZone = { TimeZoneContext.System.currentTimeZone() },
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val currentDay = MutableStateFlow(readCurrentDay())
    private val selection = MutableStateFlow<DetailsSelection?>(null)

    /** Null while no habit is open. */
    val uiState: StateFlow<HabitDetailsUiState?> =
        combine(
            repository.observeHabits(),
            repository.observeCompletions(),
            selection,
            currentDay,
        ) { habits, completions, selected, day ->
            val habit = habits.firstOrNull { it.id == selected?.habitId && it.isActive }
            if (selected == null || habit == null) {
                null
            } else {
                buildHabitDetailsUiState(
                    habit = habit,
                    completions = completions.filter { it.habitId == habit.id },
                    selectedMonth = selected.month,
                    today = day.date,
                    timeZone = day.timeZone,
                )
            }
        }.stateIn(
            scope = actionScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    init {
        // Forget a habit that disappeared, so that restoring it later does not reopen its details.
        actionScope.launch {
            repository.observeHabits().collect { habits ->
                selection.update { selected ->
                    selected?.takeIf { habits.any { it.id == selected.habitId && it.isActive } }
                }
            }
        }
    }

    fun open(habitId: Uuid) {
        refreshDate()
        selection.value = DetailsSelection(habitId)
    }

    fun close() {
        selection.value = null
    }

    fun showPreviousMonth() = moveMonth { it.minusMonth() }

    fun showNextMonth() = moveMonth { it.plusMonth() }

    fun refreshDate() {
        currentDay.value = readCurrentDay()
    }

    private fun readCurrentDay() = LocalDay(date = todayProvider(), timeZone = timeZoneProvider())

    private fun moveMonth(move: (YearMonth) -> YearMonth) {
        val currentMonth = currentDay.value.date.yearMonth
        selection.update { selected ->
            val month = move(selected?.month ?: currentMonth)
            selected?.copy(month = month.takeIf { it < currentMonth })
        }
    }
}

private fun buildHabitDetailsUiState(
    habit: Habit,
    completions: List<HabitCompletion>,
    selectedMonth: YearMonth?,
    today: LocalDate,
    timeZone: TimeZone,
): HabitDetailsUiState {
    val currentMonth = today.yearMonth
    val month = minOf(selectedMonth ?: currentMonth, currentMonth)
    val todayTotal = habit.dailyTotals(completions)[today] ?: Fixed.ZERO
    val trackedSince = habit.firstTrackedDate(completions, timeZone)
    return HabitDetailsUiState(
        habit = habit,
        todayTotal = todayTotal,
        isCompletedToday = habit.isGoalMet(todayTotal),
        streak = habit.calculateStreak(completions, today),
        completedThisWeek = habit.completedDaysInWeek(today, completions),
        completedThisMonth = habit.completedDaysInMonth(currentMonth.year, currentMonth.month, completions),
        month = month,
        days =
            habit.monthOverview(month.year, month.month, completions, today).map { day ->
                // Today can still be done, and nothing was expected before the habit started.
                if (day.status == DayStatus.MISSED && (day.isToday || day.date < trackedSince)) {
                    day.copy(status = DayStatus.REST)
                } else {
                    day
                }
            },
        canShowNextMonth = month < currentMonth,
    )
}
