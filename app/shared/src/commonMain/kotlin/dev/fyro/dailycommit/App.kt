package dev.fyro.dailycommit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import dev.fyro.dailycommit.components.AnimatedScreens
import dev.fyro.dailycommit.components.rememberLast
import dev.fyro.dailycommit.details.HabitDetailsScreen
import dev.fyro.dailycommit.details.HabitDetailsViewModel
import dev.fyro.dailycommit.domain.dailySummary
import dev.fyro.dailycommit.domain.dailyTotalsByHabit
import dev.fyro.dailycommit.entry.DayEntryViewModel
import dev.fyro.dailycommit.form.HabitEditorViewModel
import dev.fyro.dailycommit.lock.AppLock
import dev.fyro.dailycommit.lock.AppLockGate
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.reminders.ReminderAccessFactory
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.InMemoryHabitRepository
import dev.fyro.dailycommit.settings.BackupFilePickerFactory
import dev.fyro.dailycommit.settings.BackupViewModel
import dev.fyro.dailycommit.settings.SettingsScreen
import dev.fyro.dailycommit.settings.SettingsStore
import dev.fyro.dailycommit.settings.SettingsViewModel
import dev.fyro.dailycommit.settings.ThemeChoice
import dev.fyro.dailycommit.settings.dataActionsOf
import dev.fyro.dailycommit.settings.privacyActionsOf
import dev.fyro.dailycommit.settings.updateActionsOf
import dev.fyro.dailycommit.text.PreloadTextEffect
import dev.fyro.dailycommit.today.TodayLayoutMode
import dev.fyro.dailycommit.today.TodayReorderCallbacks
import dev.fyro.dailycommit.today.TodayScreen
import dev.fyro.dailycommit.today.TodayUiState
import dev.fyro.dailycommit.today.TodayViewModel
import dev.fyro.dailycommit.today.buildTodayHabitItem
import dev.fyro.dailycommit.today.weekDatesFor
import dev.fyro.dailycommit.updates.ReleaseSource
import dev.fyro.dailycommit.updates.UpdateViewModel
import dev.fyro.dailycommit.updates.checkAndCollectState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.uuid.Uuid

private val WIDE_LAYOUT_BREAKPOINT = 720.dp
private const val TODAY_SCREEN_KEY = "today"

private sealed interface AppScreen {
    /** Settings lie on top, because they can open over any other screen. */
    val depth: Int

    data object Today : AppScreen {
        override val depth = 0
    }

    data class Details(
        val habitId: Uuid,
    ) : AppScreen {
        override val depth = 1
    }

    data object Settings : AppScreen {
        override val depth = 2
    }
}

/** From the bottom up. Only the last one is visible, and going back opens the one before it. */
private fun openScreens(
    detailsHabitId: Uuid?,
    isSettingsOpen: Boolean,
): List<AppScreen> =
    listOfNotNull(
        AppScreen.Today,
        detailsHabitId?.let(AppScreen::Details),
        AppScreen.Settings.takeIf { isSettingsOpen },
    )

/**
 * @param appVersion shown in settings, or null to hide it.
 * @param backupFilePicker lets settings export and import data, or null to hide that.
 * @param releaseSource lets the app tell about new versions, or null to hide that. Needs [appVersion].
 * @param reminderAccess lets the habit form set a reminder, or null to hide that.
 * @param appLock hides the app until [onConfirmOwner] led to a confirmation, or null to hide the setting for it.
 * @param habitToOpen opens this habit, then calls [onHabitOpened] once.
 */
@Composable
fun App(
    repository: HabitRepository? = null,
    settingsStore: SettingsStore? = null,
    appVersion: String? = null,
    backupFilePicker: BackupFilePickerFactory? = null,
    reminderAccess: ReminderAccessFactory? = null,
    releaseSource: ReleaseSource? = null,
    appLock: AppLock? = null,
    onConfirmOwner: () -> Unit = {},
    habitToOpen: HabitLink? = null,
    onHabitOpened: () -> Unit = {},
) {
    val isPreview = LocalInspectionMode.current
    val hasViewModelStore = !isPreview && LocalViewModelStoreOwner.current != null
    val activeRepository = remember(repository) { repository ?: InMemoryHabitRepository() }
    val activeSettingsStore = remember(settingsStore) { settingsStore ?: SettingsStore() }
    val todayViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            TodayViewModel(repository = activeRepository, settingsStore = activeSettingsStore, scope = scope)
        }
    val detailsViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            HabitDetailsViewModel(repository = activeRepository, scope = scope)
        }
    val editorViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            HabitEditorViewModel(repository = activeRepository, scope = scope)
        }
    val dayEntryViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            DayEntryViewModel(repository = activeRepository, scope = scope)
        }
    val settingsViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            SettingsViewModel(repository = activeRepository, store = activeSettingsStore, scope = scope)
        }
    val backupViewModel =
        rememberViewModel(hasViewModelStore, activeRepository) { scope ->
            BackupViewModel(repository = activeRepository, scope = scope)
        }
    val updateViewModel =
        if (releaseSource != null && appVersion != null) {
            rememberViewModel(hasViewModelStore, activeRepository) { scope ->
                UpdateViewModel(appVersion, releaseSource, activeSettingsStore, scope = scope)
            }
        } else {
            null
        }
    val updateState = updateViewModel.checkAndCollectState()
    // Read only where they are used, so that a change does not compose the whole app again.
    val todayState = todayViewModel.uiState.collectUiState(hasViewModelStore)
    val detailsState = detailsViewModel.uiState.collectUiState(hasViewModelStore)
    val editorState = editorViewModel.uiState.collectUiState(hasViewModelStore)
    val dayEntryState = dayEntryViewModel.uiState.collectUiState(hasViewModelStore)
    val settingsState by settingsViewModel.uiState.collectUiState(hasViewModelStore)
    val backupState = backupViewModel.uiState.collectUiState(hasViewModelStore)
    val today by remember(todayState) { derivedStateOf { todayState.value.today } }
    val detailsHabitId by remember(detailsState) { derivedStateOf { detailsState.value?.habit?.id } }

    // Registered here and not in settings, because the system may restart the app while a file is being picked.
    val filePicker =
        backupFilePicker?.invoke(
            { file ->
                settingsViewModel.open()
                backupViewModel.export(file)
            },
            { file ->
                settingsViewModel.open()
                backupViewModel.prepareImport(file)
            },
        )

    // Registered here, so that the answer of the user also arrives when the form was closed meanwhile.
    val activeReminderAccess = reminderAccess?.invoke()

    OpenHabitEffect(habitToOpen) { link ->
        settingsViewModel.close()
        openHabit(link, todayViewModel, detailsViewModel, editorViewModel, dayEntryViewModel)
        onHabitOpened()
    }

    if (!isPreview) {
        val refreshDate = {
            todayViewModel.refreshDate()
            detailsViewModel.refreshDate()
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshDate() }
        LaunchedEffect(today) {
            delay(millisUntilNextMidnight(today))
            refreshDate()
        }
        PreloadTextEffect()
    }

    // Keeps the scroll position of Today while another screen is open.
    val screenStates = rememberSaveableStateHolder()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        DailyCommitTheme(
            darkTheme = settingsState.theme.isDark(),
            wide = maxWidth >= WIDE_LAYOUT_BREAKPOINT,
        ) {
            AppLockGate(appLock, onUnlock = onConfirmOwner) {
                val screens = openScreens(detailsHabitId, isSettingsOpen = settingsState.page != null)
                val screen = screens.last()
                AnimatedScreens(
                    screen = screen,
                    previous = screens.getOrNull(screens.lastIndex - 1),
                    depth = AppScreen::depth,
                    onBack = if (screen == AppScreen.Settings) settingsViewModel::back else detailsViewModel::close,
                ) { shown ->
                    when (shown) {
                        AppScreen.Today -> {
                            screenStates.SaveableStateProvider(TODAY_SCREEN_KEY) {
                                TodayScreen(
                                    uiState = todayState.value,
                                    onOpenSettings = {
                                        editorViewModel.dismissArchived()
                                        backupViewModel.dismissMessage()
                                        updateViewModel?.dismissMessage()
                                        settingsViewModel.open()
                                    },
                                    onSelectLayoutMode = todayViewModel::selectLayoutMode,
                                    onOpenCreateDialog = todayViewModel::openCreateDialog,
                                    onDismissCreateDialog = todayViewModel::dismissCreateDialog,
                                    onCreateHabit = todayViewModel::createHabit,
                                    onQuickAction = todayViewModel::onQuickAction,
                                    onOpenDetails = { habit ->
                                        editorViewModel.dismissArchived()
                                        detailsViewModel.open(habit.id)
                                    },
                                    onOpenDay = { habit, date -> dayEntryViewModel.open(habit.id, date) },
                                    reorderCallbacks =
                                        TodayReorderCallbacks(
                                            onDragStart = todayViewModel::startDragging,
                                            onDragMove = todayViewModel::moveDraggedHabit,
                                            onDragEnd = todayViewModel::finishDragging,
                                            onDragCancel = todayViewModel::cancelDragging,
                                            onMoveHabit = todayViewModel::moveHabit,
                                        ),
                                    onDismissError = todayViewModel::dismissError,
                                    archivedHabitId = editorState.value.archivedHabitId,
                                    onUndoArchive = editorViewModel::undoArchive,
                                    onDismissArchived = editorViewModel::dismissArchived,
                                    reminderAccess = activeReminderAccess,
                                )
                            }
                        }

                        is AppScreen.Details -> {
                            rememberLast(detailsState.value?.takeIf { it.habit.id == shown.habitId })?.let { details ->
                                HabitDetailsScreen(
                                    uiState = details,
                                    onBack = detailsViewModel::close,
                                    onShowPreviousMonth = detailsViewModel::showPreviousMonth,
                                    onShowNextMonth = detailsViewModel::showNextMonth,
                                    onOpenDay = { date -> dayEntryViewModel.open(shown.habitId, date) },
                                    onSelectPeriod = detailsViewModel::selectPeriod,
                                    isEditing = editorState.value.editedHabitId == shown.habitId,
                                    onEdit = { editorViewModel.edit(shown.habitId) },
                                    onCancelEdit = editorViewModel::cancel,
                                    onSaveChanges = editorViewModel::save,
                                    onArchive = editorViewModel::archive,
                                    onDelete = editorViewModel::delete,
                                    reminderAccess = activeReminderAccess,
                                )
                            }
                        }

                        AppScreen.Settings -> {
                            rememberLast(settingsState.page)?.let { page ->
                                SettingsScreen(
                                    page = page,
                                    uiState = settingsState,
                                    appVersion = appVersion,
                                    onBack = settingsViewModel::back,
                                    onOpenPage = settingsViewModel::open,
                                    onSelectTheme = settingsViewModel::setTheme,
                                    onRestoreHabit = settingsViewModel::restore,
                                    onDeleteHabit = settingsViewModel::delete,
                                    dataActions = filePicker?.let { dataActionsOf(it, backupViewModel) },
                                    backupState = backupState.value,
                                    privacyActions = privacyActionsOf(appLock, settingsViewModel, onConfirmOwner),
                                    updateActions = updateViewModel?.let(::updateActionsOf),
                                    updateState = updateState.value,
                                )
                            }
                        }
                    }
                }

                OpenDayEntry(dayEntryState, today, dayEntryViewModel)
                OpenCommitDialog(todayState, todayViewModel)
            }
        }
    }
}

@Composable
internal fun ThemeChoice.isDark(): Boolean =
    when (this) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.TRUE_BLACK -> true
        ThemeChoice.WHITE -> false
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
            onOpenSettings = {},
            onSelectLayoutMode = {},
            onOpenCreateDialog = {},
            onDismissCreateDialog = {},
            onCreateHabit = {},
            onQuickAction = {},
            onOpenDetails = {},
            onOpenDay = { _, _ -> },
        )
    }
}

private fun previewTodayUiState(): TodayUiState {
    val today = LocalDate(2026, 12, 20)
    val weekDates = weekDatesFor(today)
    val habits = previewSampleHabits()
    val totalsByHabit = previewSampleCompletions(habits, today).dailyTotalsByHabit()
    val items =
        habits.map { habit ->
            buildTodayHabitItem(habit, totalsByHabit[habit.id].orEmpty(), today, TimeZone.UTC)
        }
    return TodayUiState(
        today = today,
        weekDates = weekDates,
        habits = items,
        summary = habits.dailySummary(totalsByHabit, today),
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
