package dev.fyro.dailycommit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.fyro.dailycommit.domain.calculateStreak
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.domain.dayState
import dev.fyro.dailycommit.domain.isGoalMet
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
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock

private val WIDE_LAYOUT_BREAKPOINT = 720.dp

@Composable
fun App(repository: HabitRepository? = null) {
    val systemDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
    val isPreview = LocalInspectionMode.current
    val viewModelStoreOwner = LocalViewModelStoreOwner.current
    val fallbackScope = rememberCoroutineScope()
    val todayViewModel: TodayViewModel =
        if (!isPreview && viewModelStoreOwner != null) {
            viewModel {
                TodayViewModel(repository = repository ?: InMemoryHabitRepository())
            }
        } else {
            remember(repository) {
                TodayViewModel(
                    repository = repository ?: InMemoryHabitRepository(),
                    scope = fallbackScope,
                )
            }
        }
    val uiState by
        if (isPreview || viewModelStoreOwner == null) {
            todayViewModel.uiState.collectAsState()
        } else {
            todayViewModel.uiState.collectAsStateWithLifecycle()
        }

    if (!isPreview) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            todayViewModel.refreshDate()
        }
        LaunchedEffect(uiState.today) {
            delay(millisUntilNextMidnight(uiState.today))
            todayViewModel.refreshDate()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= WIDE_LAYOUT_BREAKPOINT

        DailyCommitTheme(
            darkTheme = isDarkTheme,
            wide = isWide,
        ) {
            TodayScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleTheme = { isDarkTheme = !isDarkTheme },
                onSelectLayoutMode = todayViewModel::selectLayoutMode,
                onOpenCreateDialog = todayViewModel::openCreateDialog,
                onDismissCreateDialog = todayViewModel::dismissCreateDialog,
                onCreateHabit = todayViewModel::createHabit,
                onQuickAction = todayViewModel::onQuickAction,
                onOpenCommitDialog = todayViewModel::openCommitDialog,
                onDismissCommitDialog = todayViewModel::dismissCommitDialog,
                onCommitEntry = todayViewModel::commitEntry,
                onUndoLatestEntry = todayViewModel::undoLatestEntry,
                onDismissError = todayViewModel::dismissError,
            )
        }
    }
}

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
            onOpenCommitDialog = { _, _ -> },
            onDismissCommitDialog = {},
            onCommitEntry = { _, _, _, _ -> },
            onUndoLatestEntry = { _, _ -> },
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
