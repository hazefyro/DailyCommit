package dev.fyro.dailycommit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.fyro.dailycommit.components.CommitEntryDialog
import dev.fyro.dailycommit.details.HabitDetailsScreen
import dev.fyro.dailycommit.details.HabitDetailsViewModel
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.dayState
import dev.fyro.dailycommit.domain.isGoalMet
import dev.fyro.dailycommit.form.HabitEditorViewModel
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.today.TodayHabitItem
import dev.fyro.dailycommit.today.TodayLayoutMode
import dev.fyro.dailycommit.today.TodayScreen
import dev.fyro.dailycommit.today.TodayUiState
import dev.fyro.dailycommit.today.TodayViewModel
import dev.fyro.dailycommit.today.weekDatesFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock

private val WIDE_LAYOUT_BREAKPOINT = 720.dp
private const val TODAY_SCREEN_KEY = "today"

@Composable
fun App(repository: HabitRepository? = null) {
    val systemDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
    val isPreview = LocalInspectionMode.current
    val hasViewModelStore = !isPreview && LocalViewModelStoreOwner.current != null
    val activeRepository = remember(repository) { repository ?: InMemoryHabitRepository() }
    val todayViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            TodayViewModel(repository = activeRepository, scope = scope)
        }
    val detailsViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            HabitDetailsViewModel(repository = activeRepository, scope = scope)
        }
    val editorViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            HabitEditorViewModel(repository = activeRepository, scope = scope)
        }
    val todayState by todayViewModel.uiState.collectUiState(hasViewModelStore)
    val detailsState by detailsViewModel.uiState.collectUiState(hasViewModelStore)
    val editorState by editorViewModel.uiState.collectUiState(hasViewModelStore)

    if (!isPreview) {
        val refreshDate = {
            todayViewModel.refreshDate()
            detailsViewModel.refreshDate()
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshDate() }
        LaunchedEffect(todayState.today) {
            delay(millisUntilNextMidnight(todayState.today))
            refreshDate()
        }
    }

    // Keeps the scroll position of Today while details are open.
    val screenStates = rememberSaveableStateHolder()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= WIDE_LAYOUT_BREAKPOINT

        DailyCommitTheme(
            darkTheme = isDarkTheme,
            wide = isWide,
        ) {
            val openDetails = detailsState
            if (openDetails == null) {
                screenStates.SaveableStateProvider(TODAY_SCREEN_KEY) {
                    TodayScreen(
                        uiState = todayState,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme },
                        onSelectLayoutMode = todayViewModel::selectLayoutMode,
                        onOpenCreateDialog = todayViewModel::openCreateDialog,
                        onDismissCreateDialog = todayViewModel::dismissCreateDialog,
                        onCreateHabit = todayViewModel::createHabit,
                        onQuickAction = todayViewModel::onQuickAction,
                        onOpenDetails = { habit ->
                            editorViewModel.dismissArchived()
                            detailsViewModel.open(habit.id)
                        },
                        onOpenCommitDialog = todayViewModel::openCommitDialog,
                        onDismissError = todayViewModel::dismissError,
                        archivedHabitId = editorState.archivedHabitId,
                        onUndoArchive = editorViewModel::undoArchive,
                        onDismissArchived = editorViewModel::dismissArchived,
                    )
                }
            } else {
                NavigationBackHandler(
                    state = rememberNavigationEventState(NavigationEventInfo.None),
                    onBackCompleted = detailsViewModel::close,
                )
                HabitDetailsScreen(
                    uiState = openDetails,
                    onBack = detailsViewModel::close,
                    onShowPreviousMonth = detailsViewModel::showPreviousMonth,
                    onShowNextMonth = detailsViewModel::showNextMonth,
                    onOpenDay = { date -> todayViewModel.openCommitDialog(openDetails.habit, date) },
                    isEditing = editorState.editedHabitId == openDetails.habit.id,
                    onEdit = { editorViewModel.edit(openDetails.habit.id) },
                    onCancelEdit = editorViewModel::cancel,
                    onSaveChanges = editorViewModel::save,
                    onArchive = editorViewModel::archive,
                    onDelete = editorViewModel::delete,
                )
            }

            todayState.commitDialogTarget?.let { target ->
                CommitEntryDialog(
                    habit = target.habit,
                    date = target.date,
                    currentTotal = target.currentTotal,
                    errorMessage = target.errorMessage,
                    onDismiss = todayViewModel::dismissCommitDialog,
                    onConfirm = { value, note ->
                        todayViewModel.commitEntry(target.habit, target.date, value, note)
                    },
                    onUndoLatest = { todayViewModel.undoLatestEntry(target.habit, target.date) },
                )
            }
        }
    }
}

/** Falls back to a view model bound to the composition in previews, where nothing can store it. */
@Composable
private inline fun <reified VM : ViewModel> rememberViewModel(
    hasViewModelStore: Boolean,
    repository: HabitRepository,
    crossinline create: (CoroutineScope?) -> VM,
): VM =
    if (hasViewModelStore) {
        viewModel { create(null) }
    } else {
        val scope = rememberCoroutineScope()
        remember(repository) { create(scope) }
    }

@Composable
private fun <T> StateFlow<T>.collectUiState(hasLifecycle: Boolean): State<T> =
    if (hasLifecycle) collectAsStateWithLifecycle() else collectAsState()

private fun millisUntilNextMidnight(today: LocalDate): Long {
    val timeZone = TimeZoneContext.System.currentTimeZone()
    val nextMidnight = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
    val remaining = (nextMidnight - Clock.System.now()).inWholeMilliseconds
    return (remaining + 1_000L).coerceAtLeast(1_000L)
}

@Preview
@Composable
private fun AppEmptyPreview() {
    App()
}

@Preview
@Composable
private fun AppTodayPreview() {
    DailyCommitTheme(darkTheme = true, wide = false) {
        TodayScreen(
            uiState = remember { previewTodayUiState() },
            isDarkTheme = true,
            onToggleTheme = {},
            onSelectLayoutMode = {},
            onOpenCreateDialog = {},
            onDismissCreateDialog = {},
            onCreateHabit = {},
            onQuickAction = {},
            onOpenDetails = {},
            onOpenCommitDialog = { _, _ -> },
        )
    }
}

private fun previewTodayUiState(): TodayUiState {
    val today = LocalDate(2026, 12, 20)
    val weekDates = weekDatesFor(today)
    val habits = previewSampleHabits()
    val completions = previewSampleCompletions(habits, today)
    val completionsByHabit = completions.groupBy { it.habitId }
    val items =
        habits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id].orEmpty()
            val todayTotal = habit.dailyTotals(habitCompletions)[today] ?: Fixed.ZERO
            TodayHabitItem(
                habit = habit,
                completions = habitCompletions,
                todayTotal = todayTotal,
                isCompletedToday = habit.isGoalMet(todayTotal),
                streak = habit.calculateStreak(habitCompletions, today),
                weekDays = weekDates.map { date -> habit.dayState(date, habitCompletions, today) },
            )
        }
    return TodayUiState(
        today = today,
        weekDates = weekDates,
        habits = items,
        summary = habits.dailySummary(completions, today),
        layoutMode = TodayLayoutMode.CARDS,
    )
}

private fun previewSampleHabits(): List<Habit> =
    listOf(
        Habit(
            name = "Daily Commit",
            type = HabitType.BOOLEAN,
            icon = HabitIcon.TERMINAL,
            color = HabitColor.EMERALD,
            sortOrder = 0,
        ),
        Habit(
            name = "Drink Water",
            type = HabitType.COUNT,
            targetValue = Fixed.of(8),
            unit = "glasses",
            icon = HabitIcon.DROPLET,
            color = HabitColor.SKY,
            sortOrder = 1,
        ),
        Habit(
            name = "Read Book",
            type = HabitType.MEASURABLE,
            targetValue = Fixed.of(100),
            unit = "pages",
            icon = HabitIcon.BOOK_OPEN,
            color = HabitColor.LAVENDER,
            sortOrder = 2,
        ),
    )

private fun previewSampleCompletions(
    habits: List<Habit>,
    today: LocalDate,
): List<HabitCompletion> {
    val (commitHabit, waterHabit, readHabit) = habits
    return buildList {
        for (daysAgo in 0..11) {
            add(
                HabitCompletion(
                    habitId = commitHabit.id,
                    value = Fixed.ONE,
                    date = today.minus(daysAgo, DateTimeUnit.DAY),
                ),
            )
        }
        for (daysAgo in 1..5) {
            add(
                HabitCompletion(
                    habitId = waterHabit.id,
                    value = Fixed.of(8),
                    date = today.minus(daysAgo, DateTimeUnit.DAY),
                ),
            )
        }
        add(HabitCompletion(habitId = waterHabit.id, value = Fixed.of(5), date = today))
        for (daysAgo in 1..6) {
            add(
                HabitCompletion(
                    habitId = readHabit.id,
                    value = Fixed.of(100),
                    date = today.minus(daysAgo, DateTimeUnit.DAY),
                ),
            )
        }
        add(HabitCompletion(habitId = readHabit.id, value = Fixed.of(40), date = today))
    }
}
