package dev.fyro.dailycommit.domain

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import dev.fyro.dailycommit.model.sumOfFixed
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** What was logged for one habit, added up for each day that has an entry. */
typealias DailyTotals = Map<LocalDate, Fixed>

/** Any entry completes a yes/no habit, also a smaller amount from when the habit had another type. */
fun Habit.isGoalMet(total: Fixed): Boolean =
    total > Fixed.ZERO && (type == HabitType.BOOLEAN || targetValue <= Fixed.ZERO || total >= targetValue)

/** Whether adding one more would go over the daily target. Never true for a count without a target. */
fun Habit.isCountGoalMet(total: Fixed): Boolean =
    type == HabitType.COUNT && targetValue > Fixed.ZERO && isGoalMet(total)

fun Habit.dailyTotals(completions: List<HabitCompletion>): DailyTotals =
    completions
        .asSequence()
        .filter { it.habitId == id && it.deletedAt == null }
        .groupBy { it.date }
        .mapValues { [_, items] -> items.sumOfFixed { it.value } }

/** The totals of every habit that has an entry. Leaves out soft-deleted entries. */
fun List<HabitCompletion>.dailyTotalsByHabit(): Map<Uuid, DailyTotals> =
    asSequence()
        .filter { it.deletedAt == null }
        .groupBy { it.habitId }
        .mapValues { [_, entries] ->
            entries.groupBy { it.date }.mapValues { [_, items] -> items.sumOfFixed { it.value } }
        }

/** Visual progress in 0.0..1.0 of a day with this [total], for heatmaps and progress bars. */
fun Habit.progressOf(total: Fixed): Double =
    when {
        total <= Fixed.ZERO -> 0.0
        isGoalMet(total) -> 1.0
        else -> (total.raw.toDouble() / targetValue.raw.toDouble()).coerceIn(0.0, 1.0)
    }

fun Habit.lastCompletionAt(
    completions: List<HabitCompletion>,
    date: LocalDate,
): Instant? =
    completions
        .asSequence()
        .filter { it.habitId == id && it.date == date && it.deletedAt == null }
        .maxOfOrNull { it.createdAt }
