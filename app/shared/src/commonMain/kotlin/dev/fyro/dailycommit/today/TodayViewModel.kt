package dev.fyro.dailycommit.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.dayState
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.uuid.Uuid

internal fun currentSystemDate(clock: Clock = Clock.System): LocalDate =
    clock.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date

private data class DialogSelection(
    val habitId: Uuid,
    val date: LocalDate,
)

private data class LocalTodayState(
    val layoutMode: TodayLayoutMode = TodayLayoutMode.CARDS,
    val isCreateDialogOpen: Boolean = false,
    val commitSelection: DialogSelection? = null,
)

class TodayViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val clock: Clock = Clock.System,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val localState = MutableStateFlow(LocalTodayState())

    val uiState: StateFlow<TodayUiState> =
        combine(
            repository.observeHabits(),
            repository.observeCompletions(),
            localState,
        ) { habits, completions, local ->
            buildTodayUiState(
                habits = habits,
                completions = completions,
                local = local,
                today = todayProvider(),
            )
        }.stateIn(
            scope = actionScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyTodayUiState(todayProvider()),
        )

    fun selectLayoutMode(mode: TodayLayoutMode) {
        localState.update { it.copy(layoutMode = mode) }
    }

    fun openCreateDialog() {
        localState.update { it.copy(isCreateDialogOpen = true) }
    }

    fun dismissCreateDialog() {
        localState.update { it.copy(isCreateDialogOpen = false) }
    }

    fun createHabit(habit: Habit) {
        val nextSortOrder =
            uiState.value.habits
                .maxOfOrNull { it.habit.sortOrder + 1 }
                ?: 0
        val habitToSave =
            if (habit.sortOrder == 0 && nextSortOrder > 0) {
                habit.copy(sortOrder = nextSortOrder)
            } else {
                habit
            }

        actionScope.launch {
            repository.saveHabit(habitToSave)
            localState.update { it.copy(isCreateDialogOpen = false) }
        }
    }

    fun onQuickAction(habit: Habit) {
        val today = todayProvider()
        when (habit.type) {
            HabitType.BOOLEAN -> {
                actionScope.launch {
                    repository.toggleBooleanCompletion(
                        habitId = habit.id,
                        date = today,
                        at = clock.now(),
                    )
                }
            }

            HabitType.COUNT -> {
                actionScope.launch {
                    repository.recordCompletion(
                        habitId = habit.id,
                        date = today,
                        value = Fixed.ONE,
                        at = clock.now(),
                    )
                }
            }

            HabitType.MEASURABLE -> {
                openCommitDialog(habit = habit, date = today)
            }
        }
    }

    fun openCommitDialog(
        habit: Habit,
        date: LocalDate = todayProvider(),
    ) {
        val today = todayProvider()
        if (date > today) return
        localState.update { it.copy(commitSelection = DialogSelection(habitId = habit.id, date = date)) }
    }

    fun dismissCommitDialog() {
        localState.update { it.copy(commitSelection = null) }
    }

    fun commitEntry(
        habit: Habit,
        date: LocalDate,
        value: Fixed,
        note: String?,
    ) {
        actionScope.launch {
            repository.recordCompletion(
                habitId = habit.id,
                date = date,
                value = value,
                note = note,
                at = clock.now(),
            )
            localState.update { it.copy(commitSelection = null) }
        }
    }

    fun undoLatestEntry(
        habit: Habit,
        date: LocalDate,
    ) {
        actionScope.launch {
            repository.undoLatestCompletion(
                habitId = habit.id,
                date = date,
                at = clock.now(),
            )
            localState.update { it.copy(commitSelection = null) }
        }
    }
}

private fun buildTodayUiState(
    habits: List<Habit>,
    completions: List<HabitCompletion>,
    local: LocalTodayState,
    today: LocalDate,
): TodayUiState {
    val activeHabits = habits.activeHabits()
    val weekDates = weekDatesFor(today)
    val completionsByHabit = completions.groupBy { it.habitId }

    val items =
        activeHabits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id].orEmpty()
            val dailyTotals = habit.dailyTotals(habitCompletions)
            val todayTotal = dailyTotals[today] ?: Fixed.ZERO
            TodayHabitItem(
                habit = habit,
                completions = habitCompletions,
                todayTotal = todayTotal,
                isCompletedToday = habit.isGoalMet(todayTotal),
                streak = habit.calculateStreak(habitCompletions, today),
                weekDays = weekDates.map { date -> habit.dayState(date, habitCompletions, today) },
            )
        }

    val commitDialogTarget =
        local.commitSelection?.let { selection ->
            val item = items.firstOrNull { it.habit.id == selection.habitId } ?: return@let null
            val currentTotal = item.habit.dailyTotals(item.completions)[selection.date] ?: Fixed.ZERO
            CommitDialogTarget(
                habit = item.habit,
                date = selection.date,
                currentTotal = currentTotal,
            )
        }

    return TodayUiState(
        today = today,
        weekDates = weekDates,
        habits = items,
        summary = activeHabits.dailySummary(completions, today),
        layoutMode = local.layoutMode,
        isCreateDialogOpen = local.isCreateDialogOpen,
        commitDialogTarget = commitDialogTarget,
    )
}

private fun emptyTodayUiState(today: LocalDate): TodayUiState =
    TodayUiState(
        today = today,
        weekDates = weekDatesFor(today),
        habits = emptyList(),
        summary =
            DailySummary(
                date = today,
                completedCount = 0,
                totalCount = 0,
                completedHabitIds = emptySet(),
            ),
    )
