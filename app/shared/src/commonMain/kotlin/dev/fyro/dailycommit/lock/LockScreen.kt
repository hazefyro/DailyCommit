package dev.fyro.dailycommit.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.lock_message
import dev.fyro.dailycommit.resources.lock_title
import dev.fyro.dailycommit.resources.lock_unlock
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_KEY = "content"
private val MESSAGE_MAX_WIDTH = 320.dp

/**
 * Shows the lock screen in place of [content] while the app is locked. Without an [appLock] it never is.
 *
 * The content leaves the composition instead of being covered, because sheets and dialogs have windows of their own
 * that would lie on top. What it saves, such as a half-filled form, is there again after unlocking.
 */
@Composable
internal fun AppLockGate(
    appLock: AppLock?,
    onUnlock: () -> Unit,
    content: @Composable () -> Unit,
) {
    val contentState = rememberSaveableStateHolder()
    if (appLock?.isLocked == true) {
        LockScreen(onUnlock)
    } else {
        contentState.SaveableStateProvider(CONTENT_KEY, content)
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.safeDrawingPadding()) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = DailyCommitTokens.Layout.pageInset, vertical = 28.dp)
                        .widthIn(max = MESSAGE_MAX_WIDTH),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = DailyCommitIcons.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(Res.string.lock_title),
                    style = DailyCommitTheme.typography.detailTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.lock_message),
                    style = DailyCommitTheme.typography.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onUnlock,
                    shape = RoundedCornerShape(DailyCommitTokens.Radius.control),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.heightIn(min = DailyCommitTokens.Layout.primaryActionHeight),
                ) {
                    Text(
                        text = stringResource(Res.string.lock_unlock),
                        style = DailyCommitTheme.typography.action,
                    )
                }
            }
        }
    }
}
