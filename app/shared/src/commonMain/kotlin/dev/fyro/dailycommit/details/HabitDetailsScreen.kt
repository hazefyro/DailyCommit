package dev.fyro.dailycommit.details

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.BackButton
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.RollingText
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.form.ExistingHabitActions
import dev.fyro.dailycommit.form.HabitDraft
import dev.fyro.dailycommit.form.HabitFormSheet
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.reminders.ReminderAccess
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_save_changes
import dev.fyro.dailycommit.resources.details_edit
import dev.fyro.dailycommit.resources.form_edit_title
import dev.fyro.dailycommit.resources.today_title
import dev.fyro.dailycommit.text.asString
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val DETAILS_MAX_WIDTH = 640.dp

@Composable
fun HabitDetailsScreen(
    uiState: HabitDetailsUiState,
    onBack: () -> Unit,
    onShowPreviousMonth: () -> Unit,
    onShowNextMonth: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onSelectPeriod: (StatisticsPeriod) -> Unit,
    isEditing: Boolean,
    onEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveChanges: (HabitDraft) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    reminderAccess: ReminderAccess? = null,
) {
    val isWide = DailyCommitTheme.isWide
    val darkTheme = DailyCommitTheme.isDark
    val habit = uiState.habit
    val accentColor = remember(habit.color, darkTheme) { habit.color.toAccentColor(darkTheme) }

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
                        .widthIn(max = DETAILS_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = DailyCommitTokens.Layout.pageInset),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = if (isWide) 20.dp else 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(destination = stringResource(Res.string.today_title), onClick = onBack)
                    EditButton(onClick = onEdit)
                }

                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    HabitDetailsTitle(habit = habit, accentColor = accentColor)
                    HabitStatsCard(stats = habitStats(uiState), accentColor = accentColor)
                    HabitMonthCard(
                        uiState = uiState,
                        accentColor = accentColor,
                        onShowPreviousMonth = onShowPreviousMonth,
                        onShowNextMonth = onShowNextMonth,
                        onOpenDay = onOpenDay,
                    )
                    uiState.statistics?.let { statistics ->
                        HabitStatisticsCard(
                            habit = habit,
                            statistics = statistics,
                            accentColor = accentColor,
                            onSelectPeriod = onSelectPeriod,
                        )
                    }
                }
            }
        }
    }

    if (isEditing) {
        HabitFormSheet(
            title = stringResource(Res.string.form_edit_title),
            submitLabel = stringResource(Res.string.action_save_changes),
            onDismiss = onCancelEdit,
            onSubmit = onSaveChanges,
            initialDraft = remember(habit.id) { HabitDraft.of(habit) },
            existingHabitActions =
                ExistingHabitActions(
                    habitName = habit.name,
                    onArchive = onArchive,
                    onDelete = onDelete,
                ),
            reminderAccess = reminderAccess,
        )
    }
}

@Composable
private fun EditButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.controlHeight),
    ) {
        Icon(
            imageVector = DailyCommitIcons.Edit,
            contentDescription = null,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(Res.string.details_edit), style = DailyCommitTheme.typography.actionWide)
    }
}

@Composable
private fun HabitDetailsTitle(
    habit: Habit,
    accentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(
            icon = habit.icon,
            accentColor = accentColor,
            containerSize = 56.dp,
            iconSize = 26.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = habit.name,
                style = DailyCommitTheme.typography.detailTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = formatHabitTarget(habit).asString(),
                style = DailyCommitTheme.typography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HabitStatsCard(
    stats: List<HabitStat>,
    accentColor: Color,
) {
    // Four values do not fit next to each other on a phone.
    val columns = if (stats.size == 4 && !DailyCommitTheme.isWide) 2 else stats.size

    DetailsCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            stats.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    row.forEachIndexed { index, stat ->
                        if (index > 0) {
                            VerticalDivider(
                                modifier = Modifier.height(40.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        HabitStatCell(stat = stat, accentColor = accentColor, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitStatCell(
    stat: HabitStat,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val style = DailyCommitTheme.typography.stat
    val isToday = stat.kind == HabitStatKind.TODAY

    Column(
        modifier = modifier.padding(horizontal = 8.dp).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Keeps the labels in line when a long value shrinks.
        val valueHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
        RollingText(stat.value.asString()) { value ->
            Text(
                text = value,
                style = style,
                color = if (isToday) accentColor else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.height(valueHeight).wrapContentHeight(),
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (stat.kind) {
                HabitStatKind.STREAK -> {
                    Icon(
                        imageVector = DailyCommitIcons.Flame,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }

                HabitStatKind.BEST -> {
                    Icon(
                        imageVector = DailyCommitIcons.Trophy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }

                HabitStatKind.TODAY, HabitStatKind.THIS_WEEK, HabitStatKind.THIS_MONTH -> {}
            }
            Text(
                text = stringResource(stat.kind.label),
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun DetailsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isWide = DailyCommitTheme.isWide
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(if (isWide) DailyCommitTokens.Radius.cardWide else DailyCommitTokens.Radius.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}
