package dev.fyro.dailycommit.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LicenseList(onOpenLicense: (License) -> Unit) {
    SettingsGroup {
        License.entries.forEachIndexed { index, license ->
            if (index > 0) SettingsDivider()
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = { onOpenLicense(license) })
                        .padding(start = 16.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = license.title,
                        style = DailyCommitTheme.typography.actionWide,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(license.licenseName),
                        style = DailyCommitTheme.typography.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RowChevron()
            }
        }
    }
}

@Composable
internal fun LicenseTextContent(license: License) {
    val paragraphs by produceState(emptyList<String>(), license) { value = license.readParagraphs() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        paragraphs.forEach { paragraph ->
            Text(
                text = paragraph,
                style = DailyCommitTheme.typography.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
