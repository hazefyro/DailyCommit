package dev.fyro.dailycommit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.model.HabitIcon

/**
 * Rounded icon badge for a habit, rendered on either a 10% accent tint or a solid accent fill.
 */
@Composable
fun HabitIconBadge(
    icon: HabitIcon,
    accentColor: Color,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    containerSize: Dp = DailyCommitTokens.Layout.controlHeight,
    iconSize: Dp = DailyCommitTokens.IconSize.habit,
    contentDescription: String? = null,
) {
    val backgroundColor =
        if (solid) {
            accentColor
        } else {
            accentColor.copy(alpha = HABIT_BADGE_ALPHA)
        }
    val iconTint =
        if (solid) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            accentColor
        }

    Box(
        modifier =
            modifier
                .size(containerSize)
                .clip(RoundedCornerShape(DailyCommitTokens.Radius.control))
                .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon.toImageVector(),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}
