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
import dev.fyro.dailycommit.repository.HabitRepository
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
            .findCompletions(habitId.toString(), date.toString())
            .filter { it.deletedAt == null }
            .map(CompletionEntity::toCompletion)

    override suspend fun getHabit(id: Uuid): Habit? =
        dao.findHabit(id.toString())?.toHabit()?.takeUnless(Habit::isDeleted)

    override suspend fun saveHabit(habit: Habit) =
        write {
            val stored = dao.findHabit(habit.id.toString())?.toHabit()
            dao.upsertHabit(habit.replacing(stored).toEntity())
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
            if (changed.isNotEmpty()) {
                dao.upsertHabits(changed.map(Habit::toEntity))
            }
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

    override suspend fun importData(data: HabitData) =
        write {
            val changes = dao.findAll().changesFrom(data)
            dao.upsertHabits(changes.habits.map(Habit::toEntity))
            dao.upsertCompletions(changes.completions.map(HabitCompletion::toEntity))
        }

    /** Waits until every change that has started is saved. */
    suspend fun finishWrites() =
        writes.coroutineContext.job.children
            .toList()
            .joinAll()

    private suspend fun <T> write(change: suspend () -> T): T =
        writes.async { database.withWriteTransaction { change() } }.await()

    private suspend fun updateHabit(
        id: Uuid,
        transform: (Habit) -> Habit,
    ) = write {
        val habit = dao.findHabit(id.toString())?.toHabit()
        if (habit != null) dao.upsertHabit(transform(habit).toEntity())
    }

    /** Applies [transform] to all entries of one day and returns the entries it added or changed. */
    private suspend fun updateDay(
        habitId: Uuid,
        date: LocalDate,
        transform: List<HabitCompletion>.(Habit) -> List<HabitCompletion>,
    ): List<HabitCompletion> =
        write {
            val habit =
                dao.findHabit(habitId.toString())?.toHabit()?.takeUnless(Habit::isDeleted)
                    ?: throw NoSuchElementException("Habit not found: $habitId")
            val before = dao.findCompletions(habitId.toString(), date.toString()).map(CompletionEntity::toCompletion)
            val changed = before.transform(habit) - before.toSet()
            dao.upsertCompletions(changed.map(HabitCompletion::toEntity))
            changed
        }
}

/** Habits share most of their days, so each date is parsed only once. */
private fun List<DailyTotalRow>.toDailyTotals(): Map<Uuid, DailyTotals> {
    val dates = HashMap<String, LocalDate>()
    return groupBy { it.habitId }
        .entries
        .associate { [habitId, rows] ->
            Uuid.parse(habitId) to
                rows.associate { row -> dates.getOrPut(row.date) { LocalDate.parse(row.date) } to Fixed(row.totalRaw) }
        }
}

private suspend fun HabitDao.findAll(): HabitData =
    HabitData(
        habits = findAllHabits().map(HabitEntity::toHabit),
        completions = findAllCompletions().map(CompletionEntity::toCompletion),
    )
