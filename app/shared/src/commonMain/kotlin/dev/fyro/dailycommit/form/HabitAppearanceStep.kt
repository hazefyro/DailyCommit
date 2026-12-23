package dev.fyro.dailycommit.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.components.toImageVector
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory

private const val ICON_COLUMNS = 6
private const val ICON_COLUMNS_WIDE = 8
private const val COLOR_COLUMNS = 8
private val ICON_CELL_HEIGHT = 48.dp

/** Second step of the form. The draft changes only when the user confirms with Done. */
@Composable
internal fun HabitAppearanceStep(
    draft: HabitDraft,
    onCancel: () -> Unit,
    onDone: (HabitIcon, HabitColor) -> Unit,
) {
    var icon by rememberSaveable { mutableStateOf(draft.icon) }
    var color by rememberSaveable { mutableStateOf(draft.color) }
    var category by rememberSaveable { mutableStateOf<HabitIconCategory?>(null) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    val query = rememberTextFieldState()

    val darkTheme = DailyCommitTheme.isDark
    val searchQuery = if (isSearching) query.text.toString() else null
    val icons =
        remember(searchQuery, category) {
            when {
                searchQuery != null -> HabitIcon.search(searchQuery)
                else -> category?.let(HabitIcon::byCategory) ?: HabitIcon.popular()
            }
        }

    SheetStep(title = "Icon and color", closeLabel = "Back without changes", onClose = onCancel) {
        AppearanceSummary(
            draft = draft.copy(icon = icon, color = color),
            title = draft.name.trim().ifEmpty { "New habit" },
        ) {
            if (draft.hasTarget && draft.isTargetValid) {
                Text(
                    text = "${draft.targetText.trim()} ${draft.unit.trim()}".trim(),
                    style = DailyCommitTheme.typography.progress,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        if (!isSearching) {
            CategoryTabs(
                selected = category,
                onSelect = { category = it },
                onOpenSearch = { isSearching = true },
            )
        } else {
            IconSearchField(
                query = query,
                onClose = {
                    isSearching = false
                    query.clearText()
                },
            )
        }

        if (icons.isEmpty()) {
            Text(
                text = "No icons found. Try another word, such as water or music.",
                style = DailyCommitTheme.typography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else {
            IconGrid(
                icons = icons,
                selected = icon,
                accentColor = color.toAccentColor(darkTheme),
                onSelect = { icon = it },
            )
        }

        FormSection(label = "Color") {
            ColorGrid(selected = color, onSelect = { color = it })
        }

        SheetPrimaryButton(label = "Done", onClick = { onDone(icon, color) })
    }
}

@Composable
private fun CategoryTabs(
    selected: HabitIconCategory?,
    onSelect: (HabitIconCategory?) -> Unit,
    onOpenSearch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            (listOf(null) + HabitIconCategory.entries).forEach { category ->
                val isSelected = category == selected
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = DailyCommitTokens.Layout.controlHeight)
                            .clip(FORM_CONTROL_SHAPE)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            ).selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(category) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = category?.displayName ?: "Popular",
                        style = DailyCommitTheme.typography.action,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        maxLines = 1,
                    )
                }
            }
        }
        SearchToggle(isOpen = false, onClick = onOpenSearch)
    }
}

@Composable
private fun IconSearchField(
    query: TextFieldState,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier.fillMaxWidth().staysAboveKeyboard(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormTextField(
            state = query,
            label = "Search icons",
            placeholder = "Search icons",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
        )
        SearchToggle(isOpen = true, onClick = onClose)
    }
}

@Composable
private fun SearchToggle(
    isOpen: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        shape = FORM_CONTROL_SHAPE,
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier = Modifier.size(DailyCommitTokens.Layout.controlHeight),
    ) {
        Icon(
            imageVector = if (isOpen) DailyCommitIcons.Close else DailyCommitIcons.Search,
            contentDescription = if (isOpen) "Close search" else "Search icons",
            modifier = Modifier.size(DailyCommitTokens.IconSize.action),
        )
    }
}

@Composable
private fun IconGrid(
    icons: List<HabitIcon>,
    selected: HabitIcon,
    accentColor: Color,
    onSelect: (HabitIcon) -> Unit,
) {
    val columns = if (DailyCommitTheme.isWide) ICON_COLUMNS_WIDE else ICON_COLUMNS

    ChoiceGrid(items = icons, columns = columns) { icon, modifier ->
        val isSelected = icon == selected
        Box(
            modifier =
                modifier
                    .height(ICON_CELL_HEIGHT)
                    .clip(FORM_CONTROL_SHAPE)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(if (isSelected) Modifier.border(2.dp, accentColor, FORM_CONTROL_SHAPE) else Modifier)
                    .semantics { contentDescription = icon.displayName }
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(icon) }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon.toImageVector(),
                contentDescription = null,
                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(DailyCommitTokens.IconSize.habit),
            )
        }
    }
}

@Composable
private fun ColorGrid(
    selected: HabitColor,
    onSelect: (HabitColor) -> Unit,
) {
    val darkTheme = DailyCommitTheme.isDark

    ChoiceGrid(items = HabitColor.entries, columns = COLOR_COLUMNS, gap = 0.dp) { color, modifier ->
        val isSelected = color == selected
        Box(
            modifier =
                modifier
                    .height(DailyCommitTokens.Layout.controlHeight)
                    .clip(FORM_CONTROL_SHAPE)
                    .semantics { contentDescription = color.displayName }
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(color) }),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else {
                                Modifier
                            },
                        ).padding(if (isSelected) 4.dp else 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.fillMaxSize().background(color.toAccentColor(darkTheme), CircleShape))
                if (isSelected) {
                    Icon(
                        imageVector = DailyCommitIcons.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(DailyCommitTokens.IconSize.action),
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ChoiceGrid(
    items: List<T>,
    columns: Int,
    gap: Dp = 8.dp,
    cell: @Composable (T, Modifier) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        items.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                row.forEach { item -> cell(item, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}
