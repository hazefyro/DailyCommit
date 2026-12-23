package dev.fyro.dailycommit.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons

/** Actions that the form offers only for a habit that already exists. */
class ExistingHabitActions(
    val onArchive: () -> Unit,
    /** Called after the user confirms. */
    val onDelete: () -> Unit,
)

@Composable
internal fun ExistingHabitSection(actions: ExistingHabitActions) {
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(FORM_CONTROL_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        ActionRow(
            icon = DailyCommitIcons.Archive,
            label = "Archive habit",
            color = MaterialTheme.colorScheme.onSurface,
            onClick = actions.onArchive,
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 14.dp),
            thickness = DailyCommitTokens.Layout.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        ActionRow(
            icon = DailyCommitIcons.Trash,
            label = "Delete habit",
            color = MaterialTheme.colorScheme.error,
            onClick = { isConfirmingDelete = true },
        )
    }

    if (isConfirmingDelete) {
        AlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text("Delete this habit?") },
            text = { Text("Its whole history will be deleted too. You cannot undo this.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirmingDelete = false
                        actions.onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDelete = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 50.dp)
                .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
        Text(
            text = label,
            style = DailyCommitTheme.typography.action,
            color = color,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = DailyCommitIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}
