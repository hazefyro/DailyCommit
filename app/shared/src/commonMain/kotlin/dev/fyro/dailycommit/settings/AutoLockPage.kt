package dev.fyro.dailycommit.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.lock.AutoLockDelay
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.auto_lock_hours
import dev.fyro.dailycommit.resources.auto_lock_immediately
import dev.fyro.dailycommit.resources.auto_lock_minutes
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor

internal val AutoLockDelay.label: UiText
    get() {
        val minutes = duration.inWholeMinutes.toInt()
        return when {
            minutes == 0 -> uiText(Res.string.auto_lock_immediately)
            minutes < 60 -> uiTextFor(minutes, Res.plurals.auto_lock_minutes)
            else -> uiTextFor(minutes / 60, Res.plurals.auto_lock_hours)
        }
    }

@Composable
internal fun AutoLockChoice(
    selected: AutoLockDelay,
    onSelect: (AutoLockDelay) -> Unit,
) {
    SettingsGroup {
        AutoLockDelay.entries.forEachIndexed { index, delay ->
            if (index > 0) SettingsDivider()
            DelayRow(delay.label.asString(), isSelected = delay == selected, onClick = { onSelect(delay) })
        }
    }
}

@Composable
private fun DelayRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = DailyCommitTheme.typography.option,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                imageVector = DailyCommitIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(DailyCommitTokens.IconSize.action),
            )
        }
    }
}
