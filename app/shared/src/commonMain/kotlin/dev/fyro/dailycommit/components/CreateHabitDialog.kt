package dev.fyro.dailycommit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitType

@Composable
fun CreateHabitDialog(
    onDismiss: () -> Unit,
    onCreate: (Habit) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(HabitType.BOOLEAN) }
    var targetText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(HabitColor.EMERALD) }
    var showErrors by remember { mutableStateOf(false) }

    val parsedTarget = targetText.replace(',', '.').toDoubleOrNull()
    val isNameValid = name.isNotBlank()
    val isTargetValid =
        selectedType == HabitType.BOOLEAN ||
            (parsedTarget != null && parsedTarget.isFinite() && parsedTarget >= 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New habit") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Read Book") },
                    singleLine = true,
                    isError = showErrors && !isNameValid,
                    supportingText = errorTextOrNull(showErrors && !isNameValid, "Name cannot be empty"),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                HabitTypeSelector(
                    selectedType = selectedType,
                    onSelectType = { type ->
                        selectedType = type
                        targetText = defaultTargetForType(type)
                    },
                )

                if (selectedType != HabitType.BOOLEAN) {
                    HabitTargetFields(
                        targetText = targetText,
                        onTargetChange = { targetText = it },
                        unit = unit,
                        onUnitChange = { unit = it },
                        showTargetError = showErrors && !isTargetValid,
                    )
                }

                HabitColorPicker(
                    selectedColor = selectedColor,
                    onSelectColor = { selectedColor = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val habit =
                        buildHabitOrNull(
                            name = name,
                            description = description,
                            type = selectedType,
                            parsedTarget = parsedTarget,
                            unit = unit,
                            color = selectedColor,
                        )
                    if (habit == null) {
                        showErrors = true
                    } else {
                        onCreate(habit)
                    }
                },
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun HabitTypeSelector(
    selectedType: HabitType,
    onSelectType: (HabitType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Type",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { onSelectType(type) },
                    label = { Text(habitTypeLabel(type)) },
                )
            }
        }
    }
}

@Composable
private fun HabitTargetFields(
    targetText: String,
    onTargetChange: (String) -> Unit,
    unit: String,
    onUnitChange: (String) -> Unit,
    showTargetError: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = targetText,
            onValueChange = onTargetChange,
            label = { Text("Daily target") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = showTargetError,
            supportingText = errorTextOrNull(showTargetError, "Enter 0 or higher"),
            modifier = Modifier.weight(1f),
        )

        OutlinedTextField(
            value = unit,
            onValueChange = onUnitChange,
            label = { Text("Unit") },
            placeholder = { Text("pages") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitColorPicker(
    selectedColor: HabitColor,
    onSelectColor: (HabitColor) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Color (${selectedColor.displayName})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HabitColor.entries.forEach { color ->
                val swatchColor = remember(color, darkTheme) { color.toAccentColor(darkTheme) }
                val isSelected = selectedColor == color
                val borderColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        swatchColor
                    }
                Box(
                    modifier =
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = borderColor,
                                shape = CircleShape,
                            ).semantics {
                                contentDescription = color.displayName
                            }.selectable(
                                selected = isSelected,
                                onClick = { onSelectColor(color) },
                                role = Role.RadioButton,
                            ),
                )
            }
        }
    }
}

private fun errorTextOrNull(
    showError: Boolean,
    message: String,
): (@Composable () -> Unit)? =
    if (showError) {
        { Text(message) }
    } else {
        null
    }

private fun buildHabitOrNull(
    name: String,
    description: String,
    type: HabitType,
    parsedTarget: Double?,
    unit: String,
    color: HabitColor,
): Habit? {
    val trimmedName = name.trim()
    val targetValue =
        if (type == HabitType.BOOLEAN) {
            1.0
        } else {
            parsedTarget?.takeIf { it.isFinite() && it >= 0.0 }
        }
    if (trimmedName.isBlank() || targetValue == null) return null

    val normalizedUnit = if (type == HabitType.BOOLEAN) null else unit.trim().ifBlank { null }

    return Habit(
        name = trimmedName,
        type = type,
        targetValue = targetValue,
        unit = normalizedUnit,
        description = description.trim().ifBlank { null },
        color = color,
    )
}

private fun defaultTargetForType(type: HabitType): String =
    when (type) {
        HabitType.BOOLEAN -> "1"
        HabitType.COUNT -> "5"
        HabitType.MEASURABLE -> "30"
    }

private fun habitTypeLabel(type: HabitType): String =
    when (type) {
        HabitType.BOOLEAN -> "Check"
        HabitType.COUNT -> "Count"
        HabitType.MEASURABLE -> "Measure"
    }
