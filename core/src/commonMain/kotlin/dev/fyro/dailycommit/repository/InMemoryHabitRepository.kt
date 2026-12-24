package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.applying
import dev.fyro.dailycommit.backup.changesFrom
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.addOneTowardGoal
import dev.fyro.dailycommit.domain.dailyTotalsByHabit
import dev.fyro.dailycommit.domain.recordCompletion
import dev.fyro.dailycommit.domain.reorderHabits
import dev.fyro.dailycommit.domain.replaceDay
import dev.fyro.dailycommit.domain.toggleBooleanCompletion
import dev.fyro.dailycommit.domain.undoLatestCompletion
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Thread-safe, in-memory [HabitRepository] backed by a [MutableStateFlow].
 *
 * Useful during early development, previews, and tests before swapping in durable storage.
 */
@Suppress("TooManyFunctions")
class InMemoryHabitRepository(
    initialHabits: List<Habit> = emptyList(),
    initialCompletions: List<HabitCompletion> = emptyList(),
) : HabitRepository {
    private val state: MutableStateFlow<HabitData>

    init {
        val habitsCopy = initialHabits.toList()
        val completionsCopy = initialCompletions.toList()
        require(habitsCopy.map(Habit::id).distinct().size == habitsCopy.size) {
            "Initial habits must have unique IDs."
        }
        state =
            MutableStateFlow(
                HabitData(
                    habits = habitsCopy,
                    completions = completionsCopy,
                ),
            )
    }

    override fun observeHabits(): Flow<List<Habit>> =
        state.map { snapshot -> snapshot.habits.filterNot(Habit::isDeleted) }.distinctUntilChanged()

    override fun observeDailyTotals(): Flow<Map<Uuid, DailyTotals>> =
        state
            .map { snapshot -> snapshot.completions }
            .distinctUntilChanged()
            .map { completions -> completions.dailyTotalsByHabit() }
            .distinctUntilChanged()

    override suspend fun getHabits(): List<Habit> = state.value.habits.filterNot(Habit::isDeleted)

    override suspend fun getDailyTotals(): Map<Uuid, DailyTotals> = state.value.completions.dailyTotalsByHabit()

    override suspend fun getCompletions(
        habitId: Uuid,
        date: LocalDate,
    ): List<HabitCompletion> =
        state.value.completions
            .filter { completion ->
                completion.habitId == habitId && completion.date == date && completion.deletedAt == null
            }.sortedWith(compareBy(HabitCompletion::createdAt, HabitCompletion::id))

    override suspend fun getHabit(id: Uuid): Habit? =
        state.value.habits.firstOrNull { habit -> habit.id == id && !habit.isDeleted }

    override suspend fun saveHabit(habit: Habit) {
        state.update { current ->
            val existingIndex = current.habits.indexOfFirst { it.id == habit.id }
            val updatedHabits =
                if (existingIndex >= 0) {
                    current.habits.toMutableList().apply { set(existingIndex, habit.replacing(get(existingIndex))) }
                } else {
                    current.habits + habit
                }
            current.copy(habits = updatedHabits)
        }
    }

    override suspend fun archiveHabit(
        id: Uuid,
        at: Instant,
    ) {
        state.updateHabitById(id) { it.archive(at) }
    }

    override suspend fun unarchiveHabit(
        id: Uuid,
        at: Instant,
    ) {
        state.updateHabitById(id) { it.unarchive(at) }
    }

    override suspend fun deleteHabit(
        id: Uuid,
        at: Instant,
    ) {
        state.updateHabitById(id) { it.delete(at) }
    }

    override suspend fun reorderHabits(
        orderedIds: List<Uuid>,
        at: Instant,
    ) {
        state.update { current ->
            current.copy(habits = current.habits.reorderHabits(orderedIds = orderedIds, at = at))
        }
    }

    override suspend fun recordCompletion(
        habitId: Uuid,
        date: LocalDate,
        value: Fixed,
        note: String?,
        at: Instant,
    ): HabitCompletion =
        state.updateAndReturn { current ->
            val habit = current.requireHabit(habitId)
            val updatedCompletions =
                current.completions.recordCompletion(
                    habit = habit,
                    date = date,
                    value = value,
                    note = note,
                    at = at,
                )
            current.copy(completions = updatedCompletions) to updatedCompletions.last()
        }

    override suspend fun addOneTowardGoal(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        state.updateAndReturn { current ->
            val habit = current.requireHabit(habitId)
            val updatedCompletions = current.completions.addOneTowardGoal(habit = habit, date = date, at = at)
            current.copy(completions = updatedCompletions) to (updatedCompletions.size > current.completions.size)
        }

    override suspend fun toggleBooleanCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        state.updateAndReturn { current ->
            val habit = current.requireHabit(habitId)
            val updatedCompletions =
                current.completions.toggleBooleanCompletion(
                    habit = habit,
                    date = date,
                    at = at,
                )
            val isCompleted =
                updatedCompletions.any { completion ->
                    completion.habitId == habitId && completion.date == date && completion.deletedAt == null
                }
            current.copy(completions = updatedCompletions) to isCompleted
        }

    override suspend fun undoLatestCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        state.updateAndReturn { current ->
            val habit = current.requireHabit(habitId)
            val activeBefore =
                current.completions.count { completion ->
                    completion.habitId == habitId && completion.date == date && completion.deletedAt == null
                }
            val updatedCompletions =
                current.completions.undoLatestCompletion(
                    habit = habit,
                    date = date,
                    at = at,
                )
            val activeAfter =
                updatedCompletions.count { completion ->
                    completion.habitId == habitId && completion.date == date && completion.deletedAt == null
                }
            current.copy(completions = updatedCompletions) to (activeAfter < activeBefore)
        }

    override suspend fun replaceDay(
        habitId: Uuid,
        date: LocalDate,
        total: Fixed,
        note: String?,
        at: Instant,
    ) {
        state.update { current ->
            val habit = current.requireHabit(habitId)
            current.copy(
                completions =
                    current.completions.replaceDay(habit = habit, date = date, total = total, note = note, at = at),
            )
        }
    }

    override suspend fun exportData(): HabitData = state.value

    override suspend fun importData(data: HabitData) {
        state.update { current -> current.applying(current.changesFrom(data)) }
    }
}

private fun MutableStateFlow<HabitData>.updateHabitById(
    id: Uuid,
    transform: (Habit) -> Habit,
) {
    update { current ->
        val index = current.habits.indexOfFirst { it.id == id }
        if (index < 0) return@update current
        val updated =
            current.habits.toMutableList().apply {
                set(index, transform(get(index)))
            }
        current.copy(habits = updated)
    }
}

private fun HabitData.requireHabit(id: Uuid): Habit =
    habits.firstOrNull { habit -> habit.id == id && !habit.isDeleted }
        ?: throw NoSuchElementException("Habit not found: $id")

private inline fun <T> MutableStateFlow<HabitData>.updateAndReturn(transform: (HabitData) -> Pair<HabitData, T>): T {
    while (true) {
        val current = value
        val (next, result) = transform(current)
        if (compareAndSet(current, next)) {
            return result
        }
    }
}
