package dev.fyro.dailycommit.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable

/** Only shows the state. The row around it handles taps, so that the whole row is one target. */
@Composable
internal fun AppSwitch(isOn: Boolean) {
    Switch(
        checked = isOn,
        onCheckedChange = null,
        colors =
            SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
    )
}
