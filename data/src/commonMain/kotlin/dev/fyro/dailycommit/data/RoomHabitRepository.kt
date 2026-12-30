package dev.fyro.dailycommit.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.changesFrom
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.addOneTowardGoal
import dev.fyro.dailycommit.domain.recordCompletion
import dev.fyro.dailycommit.domain.reorderHabits
import dev.fyro.dailycommit.domain.replaceDay
import dev.fyro.dailycommit.domain.toggleBooleanCompletion
import dev.fyro.dailycommit.domain.undoLatestCompletion
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.repository.HabitChanges
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.SyncProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [HabitRepository] that keeps data in a local SQLite database.
 *
 * Every change reads and writes inside one transaction, so concurrent calls cannot overwrite each
 * other. The rules themselves live in `:core` and are shared with the in-memory repository.
 */
@Suppress("TooManyFunctions")
internal class RoomHabitRepository(
    private val database: DailyCommitDatabase,
) : HabitRepository {
    private val dao = database.habitDao()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Runs the changes, so that one that has started is saved even when the screen that made it is closed. */
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val habits: Flow<List<Habit>> =
        dao
            .observeHabits()
            .distinctUntilChanged()
            .map { habits -> habits.map(HabitEntity::toHabit) }
            .sharedWhileObserved(scope)

    private val dailyTotals: Flow<Map<Uuid, DailyTotals>> =
        dao
            .observeDailyTotals()
            .distinctUntilChanged()
            .map(List<DailyTotalRow>::toDailyTotals)
            .sharedWhileObserved(scope)

    override fun observeHabits(): Flow<List<Habit>> = habits

    override fun observeDailyTotals(): Flow<Map<Uuid, DailyTotals>> = dailyTotals

    override suspend fun getHabits(): List<Habit> = dao.findHabits().map(HabitEntity::toHabit)

    override suspend fun getDailyTotals(): Map<Uuid, DailyTotals> = dao.findDailyTotals().toDailyTotals()

    override suspend fun getCompletions(
        habitId: Uuid,
        date: LocalDate,
    ): List<HabitCompletion> =
        dao
            .findCompletions(habitId, date)
            .filter { it.deletedAt == null }
            .map(CompletionEntity::toCompletion)

    override suspend fun getHabit(id: Uuid): Habit? = dao.findHabit(id)?.toHabit()?.takeUnless(Habit::isDeleted)

    override suspend fun saveHabit(habit: Habit) =
        write {
            val stored = dao.findHabit(habit.id)?.toHabit()
            val replacement = habit.replacing(stored)
            if (replacement != stored) save(habits = listOf(replacement))
        }

    override suspend fun archiveHabit(
        id: Uuid,
        at: Instant,
    ) = updateHabit(id) { it.archive(at) }

    override suspend fun unarchiveHabit(
        id: Uuid,
        at: Instant,
    ) = updateHabit(id) { it.unarchive(at) }

    override suspend fun deleteHabit(
        id: Uuid,
        at: Instant,
    ) = updateHabit(id) { it.delete(at) }

    override suspend fun reorderHabits(
        orderedIds: List<Uuid>,
        at: Instant,
    ) {
        write {
            val before = dao.findAllHabits().map(HabitEntity::toHabit)
            val changed = before.reorderHabits(orderedIds = orderedIds, at = at) - before.toSet()
            save(habits = changed)
        }
    }

    override suspend fun recordCompletion(
        habitId: Uuid,
        date: LocalDate,
        value: Fixed,
        note: String?,
        at: Instant,
    ): HabitCompletion =
        updateDay(habitId, date) { habit ->
            recordCompletion(habit = habit, date = date, value = value, note = note, at = at)
        }.single()

    override suspend fun addOneTowardGoal(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        updateDay(habitId, date) { habit ->
            addOneTowardGoal(habit = habit, date = date, at = at)
        }.isNotEmpty()

    override suspend fun toggleBooleanCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        updateDay(habitId, date) { habit ->
            toggleBooleanCompletion(habit = habit, date = date, at = at)
        }.any { it.deletedAt == null }

    override suspend fun undoLatestCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        updateDay(habitId, date) { habit ->
            undoLatestCompletion(habit = habit, date = date, at = at)
        }.isNotEmpty()

    override suspend fun replaceDay(
        habitId: Uuid,
        date: LocalDate,
        total: Fixed,
        note: String?,
        at: Instant,
    ) {
        updateDay(habitId, date) { habit ->
            replaceDay(habit = habit, date = date, total = total, note = note, at = at)
        }
    }

    override suspend fun exportData(): HabitData = database.withReadTransaction { dao.findAll() }

    override suspend fun importData(data: HabitData) {
        // Most syncs bring nothing new, and reading everything takes a while.
        if (data == HabitData()) return
        write {
            val changes = dao.findAll().changesFrom(data)
            save(changes.habits, changes.completions)
        }
    }

    override suspend fun getChanges(
        revision: Long,
        limit: Int,
    ): HabitChanges =
        database.withReadTransaction {
            val habits = dao.findHabitsAfter(revision, limit)
            val completions = dao.findCompletionsAfter(revision, limit)
            val lastRevision = dao.findLastRevision()
            val revisions = habits.map(HabitEntity::revision) + completions.map(CompletionEntity::revision)
            val end = revisions.sorted().take(limit).lastOrNull() ?: lastRevision
            HabitChanges(
                data =
                    HabitData(
                        habits = habits.filter { it.revision <= end }.map(HabitEntity::toHabit),
                        completions = completions.filter { it.revision <= end }.map(CompletionEntity::toCompletion),
                    ),
                lastRevision = end,
                hasMore = end < lastRevision,
            )
        }

    override suspend fun getSyncProgress(deviceId: Uuid): SyncProgress =
        dao.findSyncProgress(deviceId)?.toSyncProgress() ?: SyncProgress()

    override suspend fun saveSyncProgress(
        deviceId: Uuid,
        progress: SyncProgress,
    ) = write { dao.upsertSyncProgress(progress.toEntity(deviceId)) }

    /** Waits until every change that has started is saved. */
    suspend fun finishWrites() =
        writes.coroutineContext.job.children
            .toList()
            .joinAll()

    private suspend fun <T> write(change: suspend () -> T): T =
        writes.async { database.withWriteTransaction { change() } }.await()

    /**
     * Saves changed records under new revisions. Call it inside [write]. A record saved in any other way would never
     * reach other devices.
     */
    private suspend fun save(
        habits: List<Habit> = emptyList(),
        completions: List<HabitCompletion> = emptyList(),
    ) {
        if (habits.isEmpty() && completions.isEmpty()) return
        var revision = dao.findLastRevision()
        dao.upsertHabits(habits.map { it.toEntity(++revision) })
        dao.upsertCompletions(completions.map { it.toEntity(++revision) })
    }

    private suspend fun updateHabit(
        id: Uuid,
        transform: (Habit) -> Habit,
    ) = write {
        val habit = dao.findHabit(id)?.toHabit()
        val changed = habit?.let(transform)
        if (changed != null && changed != habit) save(habits = listOf(changed))
    }

    /** Applies [transform] to all entries of one day and returns the entries it added or changed. */
    private suspend fun updateDay(
        habitId: Uuid,
        date: LocalDate,
        transform: List<HabitCompletion>.(Habit) -> List<HabitCompletion>,
    ): List<HabitCompletion> =
        write {
            val habit =
                dao.findHabit(habitId)?.toHabit()?.takeUnless(Habit::isDeleted)
                    ?: throw NoSuchElementException("Habit not found: $habitId")
            val before = dao.findCompletions(habitId, date).map(CompletionEntity::toCompletion)
            val changed = before.transform(habit) - before.toSet()
            save(completions = changed)
            changed
        }
}

private fun List<DailyTotalRow>.toDailyTotals(): Map<Uuid, DailyTotals> =
    groupBy(DailyTotalRow::habitId).mapValues { [_, rows] -> rows.associate { it.date to Fixed(it.totalRaw) } }

private suspend fun HabitDao.findAll(): HabitData =
    HabitData(
        habits = findAllHabits().map(HabitEntity::toHabit),
        completions = findAllCompletions().map(CompletionEntity::toCompletion),
    )
