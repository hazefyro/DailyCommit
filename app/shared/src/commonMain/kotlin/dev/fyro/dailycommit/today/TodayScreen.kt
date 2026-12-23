package dev.fyro.dailycommit.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitCard
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.form.HabitFormSheet
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

private const val WIDE_CARD_COLUMNS = 2

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectLayoutMode: (TodayLayoutMode) -> Unit,
    onOpenCreateDialog: () -> Unit,
    onDismissCreateDialog: () -> Unit,
    onCreateHabit: (Habit) -> Unit,
    onQuickAction: (Habit) -> Unit,
    onOpenDetails: (Habit) -> Unit,
    onOpenCommitDialog: (Habit, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onDismissError: () -> Unit = {},
    /** Shows a message with undo while it is not null. */
    archivedHabitId: Uuid? = null,
    onUndoArchive: () -> Unit = {},
    onDismissArchived: () -> Unit = {},
) {
    val isWide = DailyCommitTheme.isWide
    val horizontalInset = if (isWide) 24.dp else DailyCommitTokens.Layout.pageInset
    val itemGap = habitListGap(uiState.layoutMode, isWide)
    val snackbarHostState = remember { SnackbarHostState() }
    var restoredHabitId by remember { mutableStateOf<Uuid?>(null) }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
    }

    LaunchedEffect(archivedHabitId) {
        if (archivedHabitId == null) return@LaunchedEffect
        val result =
            snackbarHostState.showSnackbar(
                message = "Habit archived",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
            )
        when (result) {
            SnackbarResult.ActionPerformed -> {
                restoredHabitId = archivedHabitId
                onUndoArchive()
            }

            SnackbarResult.Dismissed -> {
                onDismissArchived()
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = DailyCommitTokens.Layout.contentMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = horizontalInset),
            ) {
                TodayHeader(
                    today = uiState.today,
                    summary = uiState.summary,
                    layoutMode = uiState.layoutMode,
                    onSelectLayoutMode = onSelectLayoutMode,
                    showHabitActions = !uiState.isLoading && !uiState.isEmpty,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenCreateDialog = onOpenCreateDialog,
                    modifier = Modifier.padding(top = if (isWide) 28.dp else 16.dp, bottom = 16.dp),
                )

                if (uiState.isEmpty) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TodayEmptyState(onCreateFirstHabit = onOpenCreateDialog)
                    }
                } else if (!uiState.isLoading) {
                    if (isWide) {
                        TodayLayoutSwitcher(
                            selectedMode = uiState.layoutMode,
                            onSelectMode = onSelectLayoutMode,
                            modifier = Modifier.padding(bottom = 16.dp).widthIn(max = 360.dp),
                        )
                    }

                    TodayHabitsList(
                        uiState = uiState,
                        itemGap = itemGap,
                        isWide = isWide,
                        onQuickAction = onQuickAction,
                        onOpenDetails = onOpenDetails,
                        onOpenCommitDialog = onOpenCommitDialog,
                        restoredHabitId = restoredHabitId,
                        onShowRestored = { restoredHabitId = null },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    actionColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }

    if (uiState.isCreateDialogOpen) {
        HabitFormSheet(
            title = "New habit",
            submitLabel = "Create habit",
            onDismiss = onDismissCreateDialog,
            onSubmit = { draft -> onCreateHabit(draft.toHabit()) },
        )
    }
}

@Composable
private fun TodayHeader(
    today: LocalDate,
    summary: DailySummary,
    layoutMode: TodayLayoutMode,
    onSelectLayoutMode: (TodayLayoutMode) -> Unit,
    showHabitActions: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWide = DailyCommitTheme.isWide
    val formattedDate = remember(today) { formatTodayDate(today) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Today",
                    style =
                        if (isWide) {
                            DailyCommitTheme.typography.pageTitleWide
                        } else {
                            DailyCommitTheme.typography.pageTitle
                        },
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formattedDate,
                    style =
                        if (isWide) {
                            DailyCommitTheme.typography.dateWide
                        } else {
                            DailyCommitTheme.typography.date
                        },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box {
                val layoutMenuState = remember { LayoutMenuState() }
                val showLayoutMenu = !isWide && showHabitActions

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isWide && summary.totalCount > 0) {
                        DailySummaryBar(
                            summary = summary,
                            modifier = Modifier.width(160.dp).padding(end = 6.dp),
                        )
                    }

                    if (showLayoutMenu) {
                        HeaderIconButton(
                            icon = layoutMode.icon,
                            label = "Layout: ${layoutMode.label}",
                            onClick = layoutMenuState::open,
                        )
                    }

                    HeaderIconButton(
                        icon = if (isDarkTheme) DailyCommitIcons.Sun else DailyCommitIcons.Moon,
                        label = if (isDarkTheme) "Switch to light theme" else "Switch to dark theme",
                        onClick = onToggleTheme,
                    )

                    if (showHabitActions) {
                        AddHabitAction(
                            wide = isWide,
                            onClick = onOpenCreateDialog,
                        )
                    }
                }

                if (showLayoutMenu) {
                    TodayLayoutMenu(
                        selectedMode = layoutMode,
                        onSelectMode = onSelectLayoutMode,
                        state = layoutMenuState,
                    )
                }
            }
        }

        if (!isWide && summary.totalCount > 0) {
            DailySummaryBar(
                summary = summary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DailySummaryBar(
    summary: DailySummary,
    modifier: Modifier = Modifier,
) {
    val darkTheme = DailyCommitTheme.isDark
    val completeAccent = remember(darkTheme) { HabitColor.EMERALD.toAccentColor(darkTheme) }
    val segmentCount = summary.totalCount.coerceIn(1, 12)
    val filledSegments =
        if (summary.totalCount <= 12) {
            summary.completedCount
        } else {
            ((summary.completionRate * segmentCount).toInt()).coerceIn(0, segmentCount)
        }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${summary.completedCount} of ${summary.totalCount} completed",
            style = DailyCommitTheme.typography.progress,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(segmentCount) { index ->
                val isFilled = index < filledSegments
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isFilled) completeAccent else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                )
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    shape: Shape = CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    IconButton(
        onClick = onClick,
        shape = shape,
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
        modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(DailyCommitTokens.IconSize.headerAction),
        )
    }
}

@Composable
private fun AddHabitAction(
    wide: Boolean,
    onClick: () -> Unit,
) {
    if (wide) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight),
        ) {
            Icon(
                imageVector = DailyCommitIcons.Plus,
                contentDescription = null,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "New habit",
                style = DailyCommitTheme.typography.actionWide,
            )
        }
    } else {
        HeaderIconButton(
            icon = DailyCommitIcons.Plus,
            label = "New habit",
            onClick = onClick,
            shape = RoundedCornerShape(DailyCommitTokens.Radius.headerAction),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun TodayLayoutSwitcher(
    selectedMode: TodayLayoutMode,
    onSelectMode: (TodayLayoutMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerShape = RoundedCornerShape(DailyCommitTokens.Radius.control)
    val segmentShape = RoundedCornerShape(8.dp)

    Row(
        modifier =
            modifier
                .height(DailyCommitTokens.Layout.controlHeight)
                .clip(containerShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    BorderStroke(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                    containerShape,
                ).padding(4.dp)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TodayLayoutMode.entries.forEach { mode ->
            val isSelected = mode == selectedMode
            val background =
                if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
            val textColor =
                if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(segmentShape)
                        .background(background)
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelectMode(mode) },
                            role = Role.Tab,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mode.label,
                    style = DailyCommitTheme.typography.action,
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TodayHabitsList(
    uiState: TodayUiState,
    itemGap: Dp,
    isWide: Boolean,
    onQuickAction: (Habit) -> Unit,
    onOpenDetails: (Habit) -> Unit,
    onOpenCommitDialog: (Habit, LocalDate) -> Unit,
    restoredHabitId: Uuid?,
    onShowRestored: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // The list keeps its first visible habit in place, so one restored above it would stay out of view.
    LaunchedEffect(restoredHabitId, uiState.habits) {
        val position = uiState.habits.indexOfFirst { it.habit.id == restoredHabitId }
        if (position >= 0) {
            listState.animateScrollToItem(habitListIndex(position, uiState.layoutMode, isWide))
            onShowRestored()
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(itemGap),
    ) {
        when (uiState.layoutMode) {
            TodayLayoutMode.CARDS -> {
                if (isWide) {
                    val rows = uiState.habits.chunked(WIDE_CARD_COLUMNS)
                    items(
                        items = rows,
                        key = { row -> row.joinToString("-") { it.habit.id.toString() } },
                    ) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(itemGap),
                        ) {
                            rowItems.forEach { item ->
                                HabitCard(
                                    item = item,
                                    today = uiState.today,
                                    onCommitToday = { onQuickAction(item.habit) },
                                    onOpenDetails = { onOpenDetails(item.habit) },
                                    commitButtonLabel =
                                        formatQuickActionLabel(
                                            habit = item.habit,
                                            isCompletedToday = item.isCompletedToday,
                                            wide = true,
                                        ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.habits,
                        key = { it.habit.id.toString() },
                    ) { item ->
                        HabitCard(
                            item = item,
                            today = uiState.today,
                            onCommitToday = { onQuickAction(item.habit) },
                            onOpenDetails = { onOpenDetails(item.habit) },
                            commitButtonLabel =
                                formatQuickActionLabel(
                                    habit = item.habit,
                                    isCompletedToday = item.isCompletedToday,
                                    wide = false,
                                ),
                        )
                    }
                }
            }

            TodayLayoutMode.WEEK -> {
                item(key = "week-header") {
                    WeekHeaderRow(
                        weekDates = uiState.weekDates,
                        today = uiState.today,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(
                    items = uiState.habits,
                    key = { it.habit.id.toString() },
                ) { item ->
                    WeekHabitCard(
                        item = item,
                        onQuickAction = { onQuickAction(item.habit) },
                        onOpenDetails = { onOpenDetails(item.habit) },
                        onOpenDay = { date -> onOpenCommitDialog(item.habit, date) },
                    )
                }
            }

            TodayLayoutMode.COMPACT -> {
                items(
                    items = uiState.habits,
                    key = { it.habit.id.toString() },
                ) { item ->
                    CompactHabitRow(
                        item = item,
                        onQuickAction = { onQuickAction(item.habit) },
                        onOpenDetails = { onOpenDetails(item.habit) },
                    )
                }
            }
        }
    }
}

private fun habitListGap(
    layoutMode: TodayLayoutMode,
    isWide: Boolean,
): Dp =
    if (layoutMode == TodayLayoutMode.CARDS) {
        if (isWide) DailyCommitTokens.Layout.cardGapWide else DailyCommitTokens.Layout.cardGap
    } else {
        if (isWide) DailyCommitTokens.Layout.rowGapWide else DailyCommitTokens.Layout.rowGap
    }

/** Index of the list item that shows the habit at [position]. */
internal fun habitListIndex(
    position: Int,
    layoutMode: TodayLayoutMode,
    isWide: Boolean,
): Int =
    when (layoutMode) {
        TodayLayoutMode.CARDS -> if (isWide) position / WIDE_CARD_COLUMNS else position

        // The first item is the header. The first habit is shown together with it.
        TodayLayoutMode.WEEK -> if (position == 0) 0 else position + 1

        TodayLayoutMode.COMPACT -> position
    }
