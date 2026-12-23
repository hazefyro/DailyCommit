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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.CommitEntryDialog
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitCard
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.domain.DailySummary
import dev.fyro.dailycommit.form.HabitFormSheet
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import kotlinx.datetime.LocalDate

private const val PHONE_HEATMAP_WEEKS = 16
private const val WIDE_HEATMAP_WEEKS = 20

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
    onOpenCommitDialog: (Habit, LocalDate) -> Unit,
    onDismissCommitDialog: () -> Unit,
    onCommitEntry: (Habit, LocalDate, Fixed, String?) -> Unit,
    onUndoLatestEntry: (Habit, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onDismissError: () -> Unit = {},
) {
    val isWide = DailyCommitTheme.isWide
    val horizontalInset = if (isWide) 24.dp else DailyCommitTokens.Layout.pageInset
    val itemGap = if (isWide) DailyCommitTokens.Layout.rowGapWide else DailyCommitTokens.Layout.rowGap
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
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
                    showAddAction = !uiState.isLoading && !uiState.isEmpty,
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
                    TodayLayoutSwitcher(
                        selectedMode = uiState.layoutMode,
                        onSelectMode = onSelectLayoutMode,
                        modifier =
                            Modifier
                                .padding(bottom = 16.dp)
                                .then(if (isWide) Modifier.widthIn(max = 360.dp) else Modifier.fillMaxWidth()),
                    )

                    TodayHabitsList(
                        uiState = uiState,
                        itemGap = itemGap,
                        isWide = isWide,
                        onQuickAction = onQuickAction,
                        onOpenCommitDialog = onOpenCommitDialog,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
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

    val commitTarget = uiState.commitDialogTarget
    if (commitTarget != null) {
        CommitEntryDialog(
            habit = commitTarget.habit,
            date = commitTarget.date,
            currentTotal = commitTarget.currentTotal,
            errorMessage = commitTarget.errorMessage,
            onDismiss = onDismissCommitDialog,
            onConfirm = { value, note ->
                onCommitEntry(commitTarget.habit, commitTarget.date, value, note)
            },
            onUndoLatest = {
                onUndoLatestEntry(commitTarget.habit, commitTarget.date)
            },
        )
    }
}

@Composable
private fun TodayHeader(
    today: LocalDate,
    summary: DailySummary,
    showAddAction: Boolean,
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

                ThemeToggleButton(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                )

                if (showAddAction) {
                    AddHabitAction(
                        wide = isWide,
                        onClick = onOpenCreateDialog,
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
private fun ThemeToggleButton(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val icon = if (isDarkTheme) DailyCommitIcons.Sun else DailyCommitIcons.Moon
    val label = if (isDarkTheme) "Switch to light theme" else "Switch to dark theme"

    IconButton(
        onClick = onToggleTheme,
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight).clip(CircleShape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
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
        IconButton(
            onClick = onClick,
            colors =
                IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight).clip(CircleShape),
        ) {
            Icon(
                imageVector = DailyCommitIcons.Plus,
                contentDescription = "New habit",
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
        }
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
                    text = layoutModeLabel(mode),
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
    itemGap: androidx.compose.ui.unit.Dp,
    isWide: Boolean,
    onQuickAction: (Habit) -> Unit,
    onOpenCommitDialog: (Habit, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(itemGap),
    ) {
        when (uiState.layoutMode) {
            TodayLayoutMode.CARDS -> {
                if (isWide) {
                    val rows = uiState.habits.chunked(2)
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
                                    habit = item.habit,
                                    completions = item.completions,
                                    today = uiState.today,
                                    onCommitToday = { onQuickAction(item.habit) },
                                    onOpenCommitDialog = { onOpenCommitDialog(item.habit, uiState.today) },
                                    weeks = WIDE_HEATMAP_WEEKS,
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
                            habit = item.habit,
                            completions = item.completions,
                            today = uiState.today,
                            onCommitToday = { onQuickAction(item.habit) },
                            onOpenCommitDialog = { onOpenCommitDialog(item.habit, uiState.today) },
                            weeks = PHONE_HEATMAP_WEEKS,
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
                        today = uiState.today,
                        onQuickAction = { onQuickAction(item.habit) },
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
                        onOpenCommitDialog = { onOpenCommitDialog(item.habit, uiState.today) },
                    )
                }
            }
        }
    }
}

private fun layoutModeLabel(mode: TodayLayoutMode): String =
    when (mode) {
        TodayLayoutMode.CARDS -> "Cards"
        TodayLayoutMode.WEEK -> "Week"
        TodayLayoutMode.COMPACT -> "Compact"
    }
