package dev.fyro.dailycommit.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.today_layout_cards
import dev.fyro.dailycommit.resources.today_layout_compact
import dev.fyro.dailycommit.resources.today_layout_week
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val MENU_GAP = 8.dp
private val MENU_MIN_WIDTH = 196.dp

@Stable
internal class LayoutMenuState {
    var isOpen by mutableStateOf(false)
        private set

    fun open() {
        isOpen = true
    }

    fun dismiss() {
        isOpen = false
    }

    fun choose(
        mode: TodayLayoutMode,
        onSelectMode: (TodayLayoutMode) -> Unit,
    ) {
        onSelectMode(mode)
        dismiss()
    }
}

internal val TodayLayoutMode.label: StringResource
    get() =
        when (this) {
            TodayLayoutMode.CARDS -> Res.string.today_layout_cards
            TodayLayoutMode.WEEK -> Res.string.today_layout_week
            TodayLayoutMode.COMPACT -> Res.string.today_layout_compact
        }

internal val TodayLayoutMode.icon: ImageVector
    get() =
        when (this) {
            TodayLayoutMode.CARDS -> DailyCommitIcons.GalleryVertical
            TodayLayoutMode.WEEK -> DailyCommitIcons.Calendar
            TodayLayoutMode.COMPACT -> DailyCommitIcons.Rows3
        }

/** Opens below the box that contains it and lines up with its right edge. */
@Composable
internal fun TodayLayoutMenu(
    selectedMode: TodayLayoutMode,
    onSelectMode: (TodayLayoutMode) -> Unit,
    state: LayoutMenuState,
) {
    if (!state.isOpen) return

    val offset = with(LocalDensity.current) { (DailyCommitTokens.Layout.controlHeight + MENU_GAP).roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(x = 0, y = offset),
        onDismissRequest = state::dismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val shape = RoundedCornerShape(DailyCommitTokens.Radius.menu)
        Column(
            modifier =
                Modifier
                    .shadow(elevation = 8.dp, shape = shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer, shape)
                    .border(DailyCommitTokens.Layout.borderWidth, MaterialTheme.colorScheme.outlineVariant, shape)
                    .width(IntrinsicSize.Max)
                    .widthIn(min = MENU_MIN_WIDTH)
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp)
                    .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TodayLayoutMode.entries.forEach { mode ->
                LayoutMenuItem(
                    mode = mode,
                    isSelected = mode == selectedMode,
                    onClick = { state.choose(mode, onSelectMode) },
                )
            }
        }
    }
}

@Composable
private fun LayoutMenuItem(
    mode: TodayLayoutMode,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DailyCommitTokens.Radius.control))
                .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 46.dp)
                .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = mode.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(mode.label),
            style =
                DailyCommitTheme.typography.option.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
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
