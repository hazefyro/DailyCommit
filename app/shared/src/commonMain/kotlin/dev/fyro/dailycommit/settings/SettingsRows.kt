package dev.fyro.dailycommit.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.AppSwitch
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.settings_open_browser
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = DailyCommitTheme.typography.action,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(DailyCommitTokens.Radius.card)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant, shape),
        content = content,
    )
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        thickness = DailyCommitTokens.Layout.borderWidth,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** What a tap on a row does. The icon at its end tells it in advance. */
internal enum class RowAction {
    OPEN_PAGE,
    OPEN_BROWSER,
    RUN,
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    action: RowAction = RowAction.OPEN_PAGE,
    onClick: (() -> Unit)? = null,
) {
    SettingsRowFrame(
        icon = icon,
        label = label,
        modifier =
            if (onClick != null) {
                modifier.clickable(
                    onClickLabel =
                        if (action ==
                            RowAction.OPEN_BROWSER
                        ) {
                            stringResource(Res.string.settings_open_browser)
                        } else {
                            null
                        },
                    role = Role.Button,
                    onClick = onClick,
                )
            } else {
                modifier.semantics(mergeDescendants = true) {}
            },
    ) {
        if (value != null) {
            Text(
                text = value,
                style = DailyCommitTheme.typography.date,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            when (action) {
                RowAction.OPEN_PAGE -> RowChevron()
                RowAction.OPEN_BROWSER -> RowChevron(DailyCommitIcons.ArrowUpRight)
                RowAction.RUN -> Unit
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector,
    label: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingsRowFrame(
        icon = icon,
        label = label,
        modifier = Modifier.toggleable(value = isOn, role = Role.Switch, onValueChange = onChange),
    ) {
        AppSwitch(isOn)
    }
}

@Composable
private fun SettingsRowFrame(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    end: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(modifier)
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = DailyCommitTheme.typography.option,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        end()
    }
}

@Composable
internal fun RowChevron(icon: ImageVector = DailyCommitIcons.ChevronRight) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(DailyCommitTokens.IconSize.action),
    )
}
