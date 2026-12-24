package dev.fyro.dailycommit.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.action_back_to
import org.jetbrains.compose.resources.stringResource

/** Names the screen that opens next, for example "Today". */
@Composable
internal fun BackButton(
    destination: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.action_back_to, destination)
    TextButton(
        onClick = onClick,
        shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        // Lines the arrow up with the content below while the touch target stays wider.
        modifier =
            modifier
                .offset(x = (-12).dp)
                .heightIn(min = DailyCommitTokens.Layout.controlHeight)
                .semantics { contentDescription = description },
    ) {
        Icon(
            imageVector = DailyCommitIcons.ArrowLeft,
            contentDescription = null,
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = destination,
            style = DailyCommitTheme.typography.actionWide,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
