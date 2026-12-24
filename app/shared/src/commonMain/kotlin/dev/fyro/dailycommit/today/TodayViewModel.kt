package dev.fyro.dailycommit.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.completedDaysInMonth
import dev.fyro.dailycommit.domain.completedDaysInWeek
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dayState
import dev.fyro.dailycommit.domain.firstTrackedDate
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.domain.withoutUnfairMiss
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.model.colorForNewHabit
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random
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
    val newHabitColor: HabitColor = HabitColor.EMERALD,
    val commitSelection: DialogSelection? = null,
    val orderDraft: HabitOrderDraft? = null,
    val nextGeneration: Long = 1L,
    val errorMessage: String? = null,
)

/** Everything on the screen that depends on the history of the habits. */
private class TodayContent(
    val day: LocalDay,
    /** Active habits in their saved order. */
    val items: List<TodayHabitItem>,
    val summary: DailySummary,
    val nextSortOrder: Int,
)

/** @param calculationContext Where the history is calculated, so that it never holds up a frame. */
@Suppress("TooManyFunctions")
class TodayViewModel(
    private val repository: HabitRepository,
    private val todayProvider: () -> LocalDate = ::currentSystemDate,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZoneContext.System.currentTimeZone() },
    private val settingsStore: SettingsStore = SettingsStore(),
    scope: CoroutineScope? = null,
    calculationContext: CoroutineContext = Dispatchers.Default,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val actionScope: CoroutineScope = scope ?: viewModelScope
    private val currentDay = MutableStateFlow(readCurrentDay())
    private val localState = MutableStateFlow(LocalTodayState())
    private var nextNewSortOrder = 0
    private val savedActiveIds = MutableStateFlow<List<Uuid>>(emptyList())

    private val content: Flow<TodayContent> =
        combine(repository.observeHabits(), repository.observeDailyTotals(), currentDay, ::Triple)
            .runningFold<_, TodayContent?>(null) { previous, [habits, totalsByHabit, day] ->
                buildTodayContent(habits, totalsByHabit, day, previous)
            }.filterNotNull()
            .flowOn(calculationContext)

    val uiState: StateFlow<TodayUiState> =
        combine(content, localState, settingsStore.settings) { content, local, settings ->
            nextNewSortOrder = content.nextSortOrder
            savedActiveIds.value = content.items.map { it.habit.id }
            buildTodayUiState(content = content, local = local, layoutMode = settings.todayLayout)
        }.stateIn(
            scope = actionScope,
            started = SharingStarted.Eagerly,
            initialValue = loadingTodayUiState(currentDay.value.date, settingsStore.settings.value.todayLayout),
        )

    fun refreshDate() {
        currentDay.value = readCurrentDay()
    }

    private fun readCurrentDay() = LocalDay(date = todayProvider(), timeZone = timeZoneProvider())

    fun selectLayoutMode(mode: TodayLayoutMode) = settingsStore.setTodayLayout(mode)

    fun openCreateDialog() {
        val color =
            uiState.value.habits
                .map { it.habit }
                .colorForNewHabit(random)
        localState.update {
            it.copy(
                createDialogGeneration = it.nextGeneration,
                newHabitColor = color,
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
        val today = currentDay.value.date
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
                        repository.addOneTowardGoal(
                            habitId = habit.id,
                            date = today,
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

/** Keeps the items of [previous] whose habit and entries did not change, so that only the others are calculated. */
private fun buildTodayContent(
    habits: List<Habit>,
    totalsByHabit: Map<Uuid, DailyTotals>,
    day: LocalDay,
    previous: TodayContent?,
): TodayContent {
    val activeHabits = habits.activeHabits()
    val previousItems =
        previous
            ?.takeIf { it.day == day }
            ?.items
            .orEmpty()
            .associateBy { it.habit.id }
    return TodayContent(
        day = day,
        items =
            activeHabits.map { habit ->
                val totals = totalsByHabit[habit.id].orEmpty()
                previousItems[habit.id]?.takeIf { it.habit == habit && it.totals == totals }
                    ?: buildTodayHabitItem(habit, totals, day.date, day.timeZone)
            },
        summary = activeHabits.dailySummary(totalsByHabit, day.date),
        nextSortOrder =
            habits.maxOfOrNull { habit ->
                if (habit.sortOrder < Int.MAX_VALUE) habit.sortOrder + 1 else habit.sortOrder
            } ?: 0,
    )
}

private fun buildTodayUiState(
    content: TodayContent,
    local: LocalTodayState,
    layoutMode: TodayLayoutMode,
): TodayUiState {
    val today = content.day.date
    val items = local.orderDraft?.ids?.let(content.items::orderedBy) ?: content.items

    val commitDialogTarget =
        local.commitSelection?.let { selection ->
            val item = items.firstOrNull { it.habit.id == selection.habitId } ?: return@let null
            CommitDialogTarget(
                habit = item.habit,
                date = selection.date,
                currentTotal = item.totals[selection.date] ?: Fixed.ZERO,
                errorMessage = selection.errorMessage,
            )
        }

    return TodayUiState(
        today = today,
        weekDates = weekDatesFor(today),
        habits = items,
        summary = content.summary,
        layoutMode = layoutMode,
        isCreateDialogOpen = local.createDialogGeneration != null,
        newHabitColor = local.newHabitColor,
        commitDialogTarget = commitDialogTarget,
        errorMessage = local.errorMessage,
    )
}

/** Habits missing from [ids], such as one added in the meantime, come last. */
private fun List<TodayHabitItem>.orderedBy(ids: List<Uuid>): List<TodayHabitItem> {
    val itemsById = associateBy { it.habit.id }
    val ordered = ids.mapNotNull { itemsById[it] }
    val orderedIds = ids.toSet()
    return ordered + filterNot { it.habit.id in orderedIds }
}

internal fun buildTodayHabitItem(
    habit: Habit,
    totals: DailyTotals,
    today: LocalDate,
    timeZone: TimeZone,
): TodayHabitItem {
    val todayTotal = totals[today] ?: Fixed.ZERO
    val trackedSince = habit.firstTrackedDate(totals, timeZone)
    return TodayHabitItem(
        habit = habit,
        totals = totals,
        todayTotal = todayTotal,
        isCompletedToday = habit.isGoalMet(todayTotal),
        streak = habit.calculateStreak(totals, today),
        weekDays =
            weekDatesFor(today).map { date ->
                habit.dayState(date, totals, today).withoutUnfairMiss(trackedSince)
            },
        completedThisWeek = habit.completedDaysInWeek(today, totals),
        completedThisMonth = habit.completedDaysInMonth(today.year, today.month, totals),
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
