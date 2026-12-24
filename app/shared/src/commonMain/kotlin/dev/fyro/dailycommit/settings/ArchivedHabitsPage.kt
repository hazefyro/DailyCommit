package dev.fyro.dailycommit.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.DeleteHabitDialog
import dev.fyro.dailycommit.components.HabitIconBadge
import dev.fyro.dailycommit.components.SymbolTile
import dev.fyro.dailycommit.components.destructiveColor
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.archive_delete_habit
import dev.fyro.dailycommit.resources.archive_description
import dev.fyro.dailycommit.resources.archive_empty_message
import dev.fyro.dailycommit.resources.archive_empty_title
import dev.fyro.dailycommit.resources.archive_restore
import dev.fyro.dailycommit.resources.archive_restore_habit
import dev.fyro.dailycommit.resources.date_since
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.formatShortDate
import dev.fyro.dailycommit.text.formatShortDateWithYear
import dev.fyro.dailycommit.text.uiText
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun ArchivedHabitsPage(
    title: String,
    habits: List<ArchivedHabitItem>,
    onRestore: (Uuid) -> Unit,
    onDelete: (Uuid) -> Unit,
) {
    // An id in text form, so that the dialog survives a rotation.
    var habitIdToDelete by rememberSaveable { mutableStateOf<String?>(null) }

    if (habits.isEmpty()) {
        PageTitle(title)
        EmptyArchive()
    } else {
        PageTitle(
            title = title,
            description = stringResource(Res.string.archive_description),
        )
        Column(verticalArrangement = Arrangement.spacedBy(DailyCommitTokens.Layout.rowGap)) {
            habits.forEach { item ->
                ArchivedHabitCard(
                    item = item,
                    onRestore = { onRestore(item.habit.id) },
                    onDelete = { habitIdToDelete = item.habit.id.toString() },
                )
            }
        }
    }

    habits.firstOrNull { it.habit.id.toString() == habitIdToDelete }?.let { item ->
        DeleteHabitDialog(
            habitName = item.habit.name,
            onConfirm = {
                habitIdToDelete = null
                onDelete(item.habit.id)
            },
            onDismiss = { habitIdToDelete = null },
        )
    }
}

@Composable
private fun EmptyArchive() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 126.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SymbolTile(icon = DailyCommitIcons.Archive, tint = MaterialTheme.colorScheme.onSurface)
        Text(
            text = stringResource(Res.string.archive_empty_title),
            style = DailyCommitTheme.typography.dialogTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.archive_empty_message),
            style = DailyCommitTheme.typography.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 270.dp),
        )
    }
}

@Composable
private fun ArchivedHabitCard(
    item: ArchivedHabitItem,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    val restoreDescription = stringResource(Res.string.archive_restore_habit, item.habit.name)
    SettingsGroup {
        // The buttons move below the name when large text leaves too little room next to it.
        FlowRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 14.dp, top = 15.dp, bottom = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            HabitIdentity(item = item, modifier = Modifier.weight(1f).widthIn(min = 150.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onRestore,
                    shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier =
                        Modifier
                            .heightIn(min = DailyCommitTokens.Layout.controlHeight)
                            .semantics { contentDescription = restoreDescription },
                ) {
                    Text(
                        text = stringResource(Res.string.archive_restore),
                        style = DailyCommitTheme.typography.action,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                IconButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
                    colors =
                        IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = destructiveColor(),
                        ),
                    modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight),
                ) {
                    Icon(
                        imageVector = DailyCommitIcons.Trash,
                        contentDescription = stringResource(Res.string.archive_delete_habit, item.habit.name),
                        modifier = Modifier.size(DailyCommitTokens.IconSize.action),
                    )
                }
            }
        }
    }
}

/** Such as "Since Dec 12", with the year only when it is not the current one. */
internal fun formatArchivedSince(item: ArchivedHabitItem): UiText =
    uiText(
        Res.string.date_since,
        if (item.isArchivedThisYear) formatShortDate(item.archivedOn) else formatShortDateWithYear(item.archivedOn),
    )

@Composable
private fun HabitIdentity(
    item: ArchivedHabitItem,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HabitIconBadge(
            icon = item.habit.icon,
            accentColor = item.habit.color.toAccentColor(DailyCommitTheme.isDark),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.habit.name,
                style = DailyCommitTheme.typography.cardTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatArchivedSince(item).asString(),
                style = DailyCommitTheme.typography.progress,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
