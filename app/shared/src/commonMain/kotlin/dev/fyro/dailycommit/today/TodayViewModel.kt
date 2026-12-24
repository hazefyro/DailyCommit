package dev.fyro.dailycommit.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.completedDaysInMonth
import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.dayState
import dev.fyro.dailycommit.domain.firstTrackedDate
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.withoutUnfairMiss
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

internal fun currentSystemDate(clock: Clock = Clock.System): LocalDate =
    clock.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date

private val SAVED_ORDER_TIMEOUT = 1.seconds

private data class DialogSelection(
    val habitId: Uuid,
    val date: LocalDate,
    val generation: Long,
    val errorMessage: String? = null,
)

/** The order shown while a habit is dragged and until the new order is saved. */
private data class HabitOrderDraft(
    val ids: List<Uuid>,
    val initialIds: List<Uuid>,
    val generation: Long,
)

private data class LocalTodayState(
    val createDialogGeneration: Long? = null,
    val commitSelection: DialogSelection? = null,
    val orderDraft: HabitOrderDraft? = null,
    val nextGeneration: Long = 1L,
    val errorMessage: String? = null,
)

@Suppress("TooManyFunctions")
class TodayViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZoneContext.System.currentTimeZone() },
    private val settingsStore: SettingsStore = SettingsStore(),
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val currentDate = MutableStateFlow(todayProvider())
    private val localState = MutableStateFlow(LocalTodayState())
    private var nextNewSortOrder = 0
    private val savedActiveIds = MutableStateFlow<List<Uuid>>(emptyList())

    val uiState: StateFlow<TodayUiState> =
        combine(
            repository.observeHabits(),
            repository.observeCompletions(),
            localState,
            currentDate,
            settingsStore.settings,
        ) { habits, completions, local, today, settings ->
            nextNewSortOrder =
                habits.maxOfOrNull { habit ->
                    if (habit.sortOrder < Int.MAX_VALUE) habit.sortOrder + 1 else habit.sortOrder
                } ?: 0
            savedActiveIds.value = habits.activeHabits().map(Habit::id)
            buildTodayUiState(
                habits = habits,
                completions = completions,
                local = local,
                today = today,
                timeZone = timeZoneProvider(),
                layoutMode = settings.todayLayout,
            )
        }.stateIn(
            scope = actionScope,
            started = SharingStarted.Eagerly,
            initialValue = loadingTodayUiState(currentDate.value, settingsStore.settings.value.todayLayout),
        )

    fun refreshDate() {
        val latest = todayProvider()
        if (currentDate.value != latest) {
            currentDate.value = latest
        }
    }

    fun selectLayoutMode(mode: TodayLayoutMode) = settingsStore.setTodayLayout(mode)

    fun openCreateDialog() {
        localState.update {
            it.copy(
                createDialogGeneration = it.nextGeneration,
                nextGeneration = it.nextGeneration + 1L,
            )
        }
    }

    fun dismissCreateDialog() {
        localState.update { it.copy(createDialogGeneration = null) }
    }

    fun createHabit(habit: Habit) {
        val requestGeneration = localState.value.createDialogGeneration
        val nextSortOrder =
            maxOf(
                nextNewSortOrder,
                uiState.value.habits.maxOfOrNull { it.habit.sortOrder + 1 } ?: 0,
            )
        val habitToSave =
            if (habit.sortOrder == 0 && nextSortOrder > 0) {
                habit.copy(sortOrder = nextSortOrder)
            } else {
                habit
            }

        actionScope.launch {
            repository.saveHabit(habitToSave)
            localState.update { state ->
                if (requestGeneration != null && state.createDialogGeneration == requestGeneration) {
                    state.copy(createDialogGeneration = null)
                } else {
                    state
                }
            }
        }
    }

    fun onQuickAction(habit: Habit) {
        refreshDate()
        val today = currentDate.value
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
                    try {
                        repository.recordCompletion(
                            habitId = habit.id,
                            date = today,
                            value = Fixed.ONE,
                            at = clock.now(),
                        )
                    } catch (e: IllegalArgumentException) {
                        localState.update {
                            it.copy(errorMessage = e.message ?: "Unable to record entry.")
                        }
                    }
                }
            }

            HabitType.MEASURABLE -> {
                openCommitDialog(habit = habit, date = today)
            }
        }
    }

    private fun openCommitDialog(
        habit: Habit,
        date: LocalDate,
    ) {
        localState.update {
            it.copy(
                commitSelection =
                    DialogSelection(
                        habitId = habit.id,
                        date = date,
                        generation = it.nextGeneration,
                    ),
                nextGeneration = it.nextGeneration + 1L,
            )
        }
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
        val requestGeneration = localState.value.commitSelection?.generation
        actionScope.launch {
            try {
                repository.recordCompletion(
                    habitId = habit.id,
                    date = date,
                    value = value,
                    note = note,
                    at = clock.now(),
                )
                localState.update { state ->
                    clearCommitSelectionIfMatching(state, requestGeneration)
                }
            } catch (e: IllegalArgumentException) {
                val message = e.message ?: "Unable to record entry."
                localState.update { state ->
                    applyCommitError(state, requestGeneration, message)
                }
            }
        }
    }

    fun undoLatestEntry(
        habit: Habit,
        date: LocalDate,
    ) {
        val requestGeneration = localState.value.commitSelection?.generation
        actionScope.launch {
            repository.undoLatestCompletion(
                habitId = habit.id,
                date = date,
                at = clock.now(),
            )
            localState.update { state ->
                clearCommitSelectionIfMatching(state, requestGeneration)
            }
        }
    }

    fun dismissError() {
        localState.update { it.copy(errorMessage = null) }
    }

    fun startDragging() {
        val shownIds =
            localState.value.orderDraft?.ids
                ?: uiState.value.habits.map { it.habit.id }
        if (shownIds.size < 2) return
        localState.update {
            it.copy(
                orderDraft = HabitOrderDraft(ids = shownIds, initialIds = shownIds, generation = it.nextGeneration),
                nextGeneration = it.nextGeneration + 1L,
            )
        }
    }

    fun moveDraggedHabit(
        fromIndex: Int,
        toIndex: Int,
    ) {
        localState.update { state ->
            state.copy(orderDraft = state.orderDraft?.let { it.copy(ids = it.ids.moved(fromIndex, toIndex)) })
        }
    }

    fun finishDragging() {
        val draft = localState.value.orderDraft ?: return
        if (draft.ids == draft.initialIds) {
            clearOrderDraft(draft.generation)
            return
        }
        actionScope.launch {
            repository.reorderHabits(orderedIds = draft.ids, at = clock.now())
            // The database reports the saved order a moment later. Until then the old order would show again.
            withTimeoutOrNull(SAVED_ORDER_TIMEOUT) {
                savedActiveIds.first { saved -> saved.hasSameOrderAs(draft.ids) }
            }
            clearOrderDraft(draft.generation)
        }
    }

    fun cancelDragging() {
        localState.update { it.copy(orderDraft = null) }
    }

    /** Moves a habit without dragging and saves right away. */
    fun moveHabit(
        fromIndex: Int,
        toIndex: Int,
    ) {
        startDragging()
        moveDraggedHabit(fromIndex, toIndex)
        finishDragging()
    }

    /** Keeps the draft of a newer drag that started while this one was being saved. */
    private fun clearOrderDraft(generation: Long) {
        localState.update { state ->
            if (state.orderDraft?.generation == generation) state.copy(orderDraft = null) else state
        }
    }
}

/** Compares only the habits in both lists, since one can be added or archived in the meantime. */
private fun List<Uuid>.hasSameOrderAs(other: List<Uuid>): Boolean =
    filter { it in other } == other.filter { it in this }

internal fun <T> List<T>.moved(
    fromIndex: Int,
    toIndex: Int,
): List<T> {
    if (fromIndex == toIndex || fromIndex !in indices || toIndex !in indices) return this
    return toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
}

private fun clearCommitSelectionIfMatching(
    state: LocalTodayState,
    requestGeneration: Long?,
): LocalTodayState =
    if (requestGeneration != null && state.commitSelection?.generation == requestGeneration) {
        state.copy(commitSelection = null)
    } else {
        state
    }

private fun applyCommitError(
    state: LocalTodayState,
    requestGeneration: Long?,
    message: String,
): LocalTodayState =
    if (requestGeneration != null && state.commitSelection?.generation == requestGeneration) {
        state.copy(commitSelection = state.commitSelection.copy(errorMessage = message))
    } else {
        state.copy(errorMessage = message)
    }

private fun buildTodayUiState(
    habits: List<Habit>,
    completions: List<HabitCompletion>,
    local: LocalTodayState,
    today: LocalDate,
    timeZone: TimeZone,
    layoutMode: TodayLayoutMode,
): TodayUiState {
    val activeHabits = habits.activeHabits()
    val displayedHabits =
        local.orderDraft?.ids?.let { draftIds ->
            val activeById = activeHabits.associateBy(Habit::id)
            val ordered = draftIds.mapNotNull { activeById[it] }
            val orderedIds = ordered.mapTo(mutableSetOf(), Habit::id)
            ordered + activeHabits.filterNot { it.id in orderedIds }
        } ?: activeHabits
    val weekDates = weekDatesFor(today)
    val completionsByHabit = completions.groupBy { it.habitId }

    val items =
        displayedHabits.map { habit ->
            buildTodayHabitItem(habit, completionsByHabit[habit.id].orEmpty(), today, timeZone)
        }

    val commitDialogTarget =
        local.commitSelection?.let { selection ->
            val item = items.firstOrNull { it.habit.id == selection.habitId } ?: return@let null
            val currentTotal = item.habit.dailyTotals(item.completions)[selection.date] ?: Fixed.ZERO
            CommitDialogTarget(
                habit = item.habit,
                date = selection.date,
                currentTotal = currentTotal,
                errorMessage = selection.errorMessage,
            )
        }

    return TodayUiState(
        today = today,
        weekDates = weekDates,
        habits = items,
        summary = activeHabits.dailySummary(completions, today),
        layoutMode = layoutMode,
        isCreateDialogOpen = local.createDialogGeneration != null,
        commitDialogTarget = commitDialogTarget,
        errorMessage = local.errorMessage,
    )
}

internal fun buildTodayHabitItem(
    habit: Habit,
    completions: List<HabitCompletion>,
    today: LocalDate,
    timeZone: TimeZone,
): TodayHabitItem {
    val todayTotal = habit.dailyTotals(completions)[today] ?: Fixed.ZERO
    val trackedSince = habit.firstTrackedDate(completions, timeZone)
    return TodayHabitItem(
        habit = habit,
        completions = completions,
        todayTotal = todayTotal,
        isCompletedToday = habit.isGoalMet(todayTotal),
        streak = habit.calculateStreak(completions, today),
        weekDays =
            weekDatesFor(today).map { date ->
                habit.dayState(date, completions, today).withoutUnfairMiss(trackedSince)
            },
        trackedSince = trackedSince,
        completedThisWeek = habit.completedDaysInWeek(today, completions),
        completedThisMonth = habit.completedDaysInMonth(today.year, today.month, completions),
    )
}

private fun loadingTodayUiState(
    today: LocalDate,
    layoutMode: TodayLayoutMode,
): TodayUiState =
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
        layoutMode = layoutMode,
        isLoading = true,
    )
