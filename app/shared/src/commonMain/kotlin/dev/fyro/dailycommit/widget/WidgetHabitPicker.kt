package dev.fyro.dailycommit.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.isDark
import dev.fyro.dailycommit.lock.AppLock
import dev.fyro.dailycommit.lock.AppLockGate
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.activeHabits
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.widget_choose_title
import dev.fyro.dailycommit.resources.widget_picker_empty
import dev.fyro.dailycommit.resources.widget_picker_message
import dev.fyro.dailycommit.resources.widget_picker_open_app
import dev.fyro.dailycommit.settings.PageTitle
import dev.fyro.dailycommit.settings.SettingsDivider
import dev.fyro.dailycommit.settings.SettingsGroup
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

private val PICKER_MAX_WIDTH = 640.dp

/** A whole screen that asks which habit a widget shows. */
@Composable
fun WidgetHabitPicker(
    repository: HabitRepository,
    settingsStore: SettingsStore,
    appLock: AppLock,
    onConfirmOwner: () -> Unit,
    selectedHabitId: Uuid?,
    onSelect: (Uuid) -> Unit,
    onOpenApp: () -> Unit,
) {
    val settings by settingsStore.settings.collectAsState()
    // Null until the habits are read, so that the empty message does not flash.
    val habits by remember(repository) { repository.observeHabits().map { it.activeHabits() } }
        .collectAsState(initial = null)

    DailyCommitTheme(darkTheme = settings.theme.isDark()) {
        AppLockGate(appLock, onUnlock = onConfirmOwner) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.safeDrawingPadding()) {
                    Column(
                        modifier =
                            Modifier
                                .widthIn(max = PICKER_MAX_WIDTH)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = DailyCommitTokens.Layout.pageInset, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        val shown = habits
                        if (shown != null) {
                            PageTitle(
                                title = stringResource(Res.string.widget_choose_title),
                                description =
                                    stringResource(
                                        if (shown.isEmpty()) {
                                            Res.string.widget_picker_empty
                                        } else {
                                            Res.string.widget_picker_message
                                        },
                                    ),
                            )
                            if (shown.isEmpty()) {
                                OpenAppButton(onOpenApp)
                            } else {
                                HabitList(
                                    shown,
                                    selectedHabitId,
                                    onSelect,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitList(
    habits: List<Habit>,
    selectedHabitId: Uuid?,
    onSelect: (Uuid) -> Unit,
) {
    SettingsGroup {
        habits.forEachIndexed { index, habit ->
            if (index > 0) SettingsDivider()
            HabitRow(habit, isSelected = habit.id == selectedHabitId, onClick = { onSelect(habit.id) })
        }
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val accentColor = habit.color.toAccentColor(DailyCommitTheme.isDark)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(icon = habit.icon, accentColor = accentColor)
        Text(
            text = habit.name,
            style = DailyCommitTheme.typography.cardTitle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                imageVector = DailyCommitIcons.Check,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
        }
    }
}

@Composable
private fun OpenAppButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.primaryActionHeight),
    ) {
        Text(
            text = stringResource(Res.string.widget_picker_open_app),
            style = DailyCommitTheme.typography.action,
        )
    }
}
