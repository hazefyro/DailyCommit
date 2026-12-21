package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.domain.recordCompletion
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

private data class InMemorySnapshot(
    val habits: List<Habit>,
    val completions: List<HabitCompletion>,
)

/**
 * Thread-safe, in-memory [HabitRepository] backed by a [MutableStateFlow].
 *
 * Useful during early development, previews, and tests before swapping in durable storage.
 */
class InMemoryHabitRepository(
    initialHabits: List<Habit> = emptyList(),
    initialCompletions: List<HabitCompletion> = emptyList(),
) : HabitRepository {
    private val state: MutableStateFlow<InMemorySnapshot>

    init {
        val habitsCopy = initialHabits.toList()
        val completionsCopy = initialCompletions.toList()
        require(habitsCopy.map(Habit::id).distinct().size == habitsCopy.size) {
            "Initial habits must have unique IDs."
        }
        state =
            MutableStateFlow(
                InMemorySnapshot(
                    habits = habitsCopy,
                    completions = completionsCopy,
                ),
            )
    }

    override fun observeHabits(): Flow<List<Habit>> =
        state.map { snapshot -> snapshot.habits.filterNot(Habit::isDeleted) }.distinctUntilChanged()

    override fun observeCompletions(): Flow<List<HabitCompletion>> =
        state
            .map { snapshot -> snapshot.completions.filter { completion -> completion.deletedAt == null } }
            .distinctUntilChanged()

    override suspend fun getHabit(id: Uuid): Habit? =
        state.value.habits.firstOrNull { habit -> habit.id == id && !habit.isDeleted }

    override suspend fun saveHabit(habit: Habit) {
        state.update { current ->
            val existingIndex = current.habits.indexOfFirst { it.id == habit.id }
            val updatedHabits =
                if (existingIndex >= 0) {
                    current.habits.toMutableList().apply { set(existingIndex, habit) }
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
}

private fun MutableStateFlow<InMemorySnapshot>.updateHabitById(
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

private fun InMemorySnapshot.requireHabit(id: Uuid): Habit =
    habits.firstOrNull { habit -> habit.id == id && !habit.isDeleted }
        ?: throw NoSuchElementException("Habit not found: $id")

private inline fun <T> MutableStateFlow<InMemorySnapshot>.updateAndReturn(
    transform: (InMemorySnapshot) -> Pair<InMemorySnapshot, T>,
): T {
    while (true) {
        val current = value
        val (next, result) = transform(current)
        if (compareAndSet(current, next)) {
            return result
        }
    }
}
