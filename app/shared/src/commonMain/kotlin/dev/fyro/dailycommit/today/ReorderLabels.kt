package dev.fyro.dailycommit.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.today_move_down
import dev.fyro.dailycommit.resources.today_move_up
import org.jetbrains.compose.resources.stringResource

/** Names of the actions that move a habit without dragging. */
@Immutable
internal data class ReorderLabels(
    val moveUp: String,
    val moveDown: String,
)

@Composable
internal fun reorderLabels() =
    ReorderLabels(
        moveUp = stringResource(Res.string.today_move_up),
        moveDown = stringResource(Res.string.today_move_down),
    )
