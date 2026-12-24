package dev.fyro.dailycommit.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.completedDaysInMonth
import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.domain.firstTrackedDate
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.monthOverview
import dev.fyro.dailycommit.domain.statistics
import dev.fyro.dailycommit.domain.withoutUnfairMiss
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.today.LocalDay
import dev.fyro.dailycommit.today.currentSystemDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
import kotlin.coroutines.CoroutineContext
import kotlin.uuid.Uuid

private data class DetailsSelection(
    val habitId: Uuid,
    /** Null follows the current month, also when a new one starts. */
    val month: YearMonth? = null,
    val period: StatisticsPeriod = StatisticsPeriod.LAST_YEAR,
)

/** @param calculationContext Where the history is calculated, so that it never holds up a frame. */
class HabitDetailsViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val timeZoneProvider: () -> TimeZone = { TimeZoneContext.System.currentTimeZone() },
    scope: CoroutineScope? = null,
    calculationContext: CoroutineContext = Dispatchers.Default,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val currentDay = MutableStateFlow(readCurrentDay())
    private val selection = MutableStateFlow<DetailsSelection?>(null)

    /** Null while no habit is open. */
    val uiState: StateFlow<HabitDetailsUiState?> =
        combine(
            repository.observeHabits(),
            repository.observeDailyTotals(),
            selection,
            currentDay,
        ) { habits, totalsByHabit, selected, day ->
            val habit = habits.firstOrNull { it.id == selected?.habitId && it.isActive }
            if (selected == null || habit == null) {
                null
            } else {
                buildHabitDetailsUiState(
                    habit = habit,
                    totals = totalsByHabit[habit.id].orEmpty(),
                    selected = selected,
                    today = day.date,
                    timeZone = day.timeZone,
                )
            }
        }.flowOn(calculationContext).stateIn(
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

    fun selectPeriod(period: StatisticsPeriod) = selection.update { it?.copy(period = period) }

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
    totals: DailyTotals,
    selected: DetailsSelection,
    today: LocalDate,
    timeZone: TimeZone,
): HabitDetailsUiState {
    val currentMonth = today.yearMonth
    val month = minOf(selected.month ?: currentMonth, currentMonth)
    val todayTotal = totals[today] ?: Fixed.ZERO
    val trackedSince = habit.firstTrackedDate(totals, timeZone)
    return HabitDetailsUiState(
        habit = habit,
        todayTotal = todayTotal,
        isCompletedToday = habit.isGoalMet(todayTotal),
        streak = habit.calculateStreak(totals, today),
        completedThisWeek = habit.completedDaysInWeek(today, totals),
        completedThisMonth = habit.completedDaysInMonth(currentMonth.year, currentMonth.month, totals),
        month = month,
        days =
            habit
                .monthOverview(month.year, month.month, totals, today)
                .map { day -> day.withoutUnfairMiss(trackedSince) },
        canShowNextMonth = month < currentMonth,
        statistics = habit.statistics(totals, selected.period, trackedSince, today),
    )
}
