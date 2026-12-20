package dev.fyro.dailycommit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.components.CommitEntryDialog
import dev.fyro.dailycommit.components.CreateHabitDialog
import dev.fyro.dailycommit.components.HabitCard
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

@Composable
@Preview
fun App() {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    val today = remember { Clock.System.todayIn(TimeZoneContext.System.currentTimeZone()) }

    var habits by remember { mutableStateOf(createSampleHabits()) }
    var completions by remember(today) {
        mutableStateOf(createSampleCompletions(habits, today))
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var commitDialogHabit by remember { mutableStateOf<Habit?>(null) }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .safeContentPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier =
                        Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "DailyCommit",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            FilledTonalButton(onClick = { showCreateDialog = true }) {
                                Text("+ New habit")
                            }
                        }
                    }

                    items(habits, key = { it.id.toString() }) { habit ->
                        HabitCard(
                            habit = habit,
                            completions = completions,
                            today = today,
                            onCommitToday = {
                                if (habit.type == HabitType.MEASURABLE) {
                                    commitDialogHabit = habit
                                } else {
                                    completions =
                                        applyQuickCommit(
                                            habit = habit,
                                            completions = completions,
                                            today = today,
                                        )
                                }
                            },
                            onOpenCommitDialog = {
                                commitDialogHabit = habit
                            },
                        )
                    }
                }
            }

            if (showCreateDialog) {
                CreateHabitDialog(
                    onDismiss = { showCreateDialog = false },
                    onCreate = { newHabit ->
                        habits = listOf(newHabit) + habits
                        showCreateDialog = false
                    },
                )
            }

            commitDialogHabit?.let { selectedHabit ->
                CommitEntryDialog(
                    habit = selectedHabit,
                    date = today,
                    onDismiss = { commitDialogHabit = null },
                    onConfirm = { value, note ->
                        val now = Clock.System.now()
                        completions = completions +
                            HabitCompletion(
                                habitId = selectedHabit.id,
                                value = value,
                                date = today,
                                note = note,
                                createdAt = now,
                                updatedAt = now,
                            )
                        commitDialogHabit = null
                    },
                )
            }
        }
    }
}

private fun applyQuickCommit(
    habit: Habit,
    completions: List<HabitCompletion>,
    today: LocalDate,
): List<HabitCompletion> {
    val now = Clock.System.now()
    if (habit.type == HabitType.BOOLEAN) {
        val activeToday =
            completions.any {
                it.habitId == habit.id && it.date == today && it.deletedAt == null
            }
        if (activeToday) {
            return completions.map { completion ->
                if (completion.habitId == habit.id && completion.date == today && completion.deletedAt == null) {
                    completion.copy(updatedAt = now, deletedAt = now)
                } else {
                    completion
                }
            }
        }
    }
    return completions +
        HabitCompletion(
            habitId = habit.id,
            value = 1.0,
            date = today,
            createdAt = now,
            updatedAt = now,
        )
}

private fun createSampleHabits(): List<Habit> =
    listOf(
        Habit(
            name = "Daily Commit",
            type = HabitType.BOOLEAN,
            description = "Ship at least one small improvement",
            colorHex = "#2EA043",
        ),
        Habit(
            name = "Drink Water",
            type = HabitType.COUNT,
            targetValue = 8.0,
            unit = "glasses",
            colorHex = "#1F6FEB",
        ),
        Habit(
            name = "Read Book",
            type = HabitType.MEASURABLE,
            targetValue = 100.0,
            unit = "pages",
            colorHex = "#8957E5",
        ),
    )

private fun createSampleCompletions(
    habits: List<Habit>,
    today: LocalDate,
): List<HabitCompletion> =
    buildList {
        habits.forEachIndexed { index, habit ->
            for (daysAgo in 1..120) {
                val hash = (daysAgo * (index + 3) + daysAgo / 5) % 10
                val ratio =
                    when {
                        hash < 3 -> 0.0
                        habit.type == HabitType.BOOLEAN -> 1.0
                        hash < 5 -> 0.25
                        hash < 7 -> 0.5
                        hash < 9 -> 0.75
                        else -> 1.0
                    }
                if (ratio > 0.0) {
                    val value = (habit.targetValue * ratio).coerceAtLeast(1.0)
                    add(
                        HabitCompletion(
                            habitId = habit.id,
                            value = value,
                            date = today.minus(daysAgo, DateTimeUnit.DAY),
                        ),
                    )
                }
            }
        }
    }
