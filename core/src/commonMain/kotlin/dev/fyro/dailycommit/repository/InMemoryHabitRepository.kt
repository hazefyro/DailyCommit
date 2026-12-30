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
    private val state: MutableStateFlow<StoredData>
    private val syncProgress = MutableStateFlow(emptyMap<Uuid, SyncProgress>())

    private val data: HabitData
        get() = state.value.data

    init {
        val habitsCopy = initialHabits.toList()
        val completionsCopy = initialCompletions.toList()
        require(habitsCopy.map(Habit::id).distinct().size == habitsCopy.size) {
            "Initial habits must have unique IDs."
        }
        state =
            MutableStateFlow(
                StoredData().replacingData(
                    HabitData(
                        habits = habitsCopy,
                        completions = completionsCopy,
                    ),
                ),
            )
    }

    override fun observeHabits(): Flow<List<Habit>> =
        state.map { snapshot -> snapshot.data.habits.filterNot(Habit::isDeleted) }.distinctUntilChanged()

    override fun observeDailyTotals(): Flow<Map<Uuid, DailyTotals>> =
        state
            .map { snapshot -> snapshot.data.completions }
            .distinctUntilChanged()
            .map { completions -> completions.dailyTotalsByHabit() }
            .distinctUntilChanged()

    override suspend fun getHabits(): List<Habit> = data.habits.filterNot(Habit::isDeleted)

    override suspend fun getDailyTotals(): Map<Uuid, DailyTotals> = data.completions.dailyTotalsByHabit()

    override suspend fun getCompletions(
        habitId: Uuid,
        date: LocalDate,
    ): List<HabitCompletion> =
        data.completions
            .filter { completion ->
                completion.habitId == habitId && completion.date == date && completion.deletedAt == null
            }.sortedWith(compareBy(HabitCompletion::createdAt, HabitCompletion::id))

    override suspend fun getHabit(id: Uuid): Habit? =
        data.habits.firstOrNull { habit -> habit.id == id && !habit.isDeleted }

    override suspend fun saveHabit(habit: Habit) {
        state.updateData { current ->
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
        state.updateData { current ->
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
        state.updateData { current ->
            val habit = current.requireHabit(habitId)
            current.copy(
                completions =
                    current.completions.replaceDay(habit = habit, date = date, total = total, note = note, at = at),
            )
        }
    }

    override suspend fun exportData(): HabitData = data

    override suspend fun importData(data: HabitData) {
        state.updateData { current -> current.applying(current.changesFrom(data)) }
    }

    override suspend fun getChanges(
        revision: Long,
        limit: Int,
    ): HabitChanges = state.value.changesAfter(revision, limit)

    override suspend fun getSyncProgress(deviceId: Uuid): SyncProgress = syncProgress.value[deviceId] ?: SyncProgress()

    override suspend fun saveSyncProgress(
        deviceId: Uuid,
        progress: SyncProgress,
    ) = syncProgress.update { it + (deviceId to progress) }
}

/** The [data] with the revision of every record in it. */
private data class StoredData(
    val data: HabitData = HabitData(),
    val habitRevisions: Map<Uuid, Long> = emptyMap(),
    val completionRevisions: Map<Uuid, Long> = emptyMap(),
    val lastRevision: Long = 0,
) {
    /** Gives a new revision to each record that is new or different in [next]. */
    fun replacingData(next: HabitData): StoredData {
        var revision = lastRevision
        val changedHabits = (next.habits - data.habits.toSet()).associate { it.id to ++revision }
        val changedCompletions = (next.completions - data.completions.toSet()).associate { it.id to ++revision }
        return StoredData(
            data = next,
            habitRevisions = habitRevisions + changedHabits,
            completionRevisions = completionRevisions + changedCompletions,
            lastRevision = revision,
        )
    }

    fun changesAfter(
        revision: Long,
        limit: Int,
    ): HabitChanges {
        val changed = (habitRevisions.values + completionRevisions.values).filter { it > revision }.sorted()
        val end = changed.take(limit).lastOrNull() ?: lastRevision
        val range = revision + 1..end
        return HabitChanges(
            data =
                HabitData(
                    habits = data.habits.changedIn(range) { habitRevisions.getValue(it.id) },
                    completions = data.completions.changedIn(range) { completionRevisions.getValue(it.id) },
                ),
            lastRevision = end,
            hasMore = end < lastRevision,
        )
    }
}

private fun <T> List<T>.changedIn(
    revisions: LongRange,
    revisionOf: (T) -> Long,
): List<T> = filter { revisionOf(it) in revisions }.sortedBy(revisionOf)

private fun MutableStateFlow<StoredData>.updateData(transform: (HabitData) -> HabitData) =
    update { current -> current.replacingData(transform(current.data)) }

private fun MutableStateFlow<StoredData>.updateHabitById(
    id: Uuid,
    transform: (Habit) -> Habit,
) {
    updateData { current ->
        val index = current.habits.indexOfFirst { it.id == id }
        if (index < 0) return@updateData current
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

private inline fun <T> MutableStateFlow<StoredData>.updateAndReturn(transform: (HabitData) -> Pair<HabitData, T>): T {
    while (true) {
        val current = value
        val (next, result) = transform(current.data)
        if (compareAndSet(current, current.replacingData(next))) {
            return result
        }
    }
}
