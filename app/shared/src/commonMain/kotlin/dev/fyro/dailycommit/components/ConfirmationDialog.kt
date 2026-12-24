package dev.fyro.dailycommit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_cancel
import dev.fyro.dailycommit.resources.delete_action
import dev.fyro.dailycommit.resources.delete_message
import dev.fyro.dailycommit.resources.delete_title
import org.jetbrains.compose.resources.stringResource

/** The accent of actions that destroy data. */
@Composable
internal fun destructiveColor(): Color = HabitColor.CORAL.toAccentColor(DailyCommitTheme.isDark)

@Composable
internal fun DeleteHabitDialog(
    habitName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmationDialog(
        icon = DailyCommitIcons.Trash,
        title = stringResource(Res.string.delete_title, habitName),
        message = stringResource(Res.string.delete_message),
        confirmLabel = stringResource(Res.string.delete_action),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        iconColor = destructiveColor(),
        confirmColor = destructiveColor(),
    )
}

/** Asks before an action that changes a lot of data. */
@Composable
internal fun ConfirmationDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    iconColor: Color = MaterialTheme.colorScheme.onSurface,
    confirmColor: Color = MaterialTheme.colorScheme.primary,
) {
    AppDialog(onDismiss = onDismiss) {
        SymbolTile(icon = icon, tint = iconColor)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = DailyCommitTheme.typography.dialogTitle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = message,
                style = DailyCommitTheme.typography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialogButton(
                label = confirmLabel,
                containerColor = confirmColor,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = onConfirm,
            )
            DialogButton(
                label = stringResource(Res.string.action_cancel),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onDismiss,
            )
        }
    }
}

/** A dialog with centered content that scrolls when it does not fit. */
@Composable
internal fun AppDialog(
    onDismiss: () -> Unit,
    margin: Dp = 31.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(DailyCommitTokens.Radius.dialog)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier =
                Modifier
                    .padding(horizontal = margin, vertical = 16.dp)
                    .widthIn(max = 350.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant, shape)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

/** An icon on a raised tile, above a centered message. */
@Composable
internal fun SymbolTile(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier =
            Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(DailyCommitTokens.Radius.card))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun DialogButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        modifier = Modifier.fillMaxWidth().heightIn(min = DailyCommitTokens.Layout.primaryActionHeight),
    ) {
        Text(text = label, style = DailyCommitTheme.typography.actionWide)
    }
}
