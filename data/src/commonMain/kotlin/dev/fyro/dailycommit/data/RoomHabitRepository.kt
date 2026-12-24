package dev.fyro.dailycommit.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.changesFrom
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

    override fun observeHabits(): Flow<List<Habit>> =
        dao
            .observeHabits()
            .distinctUntilChanged()
            .map { habits -> habits.map(HabitEntity::toHabit) }
            .flowOn(Dispatchers.Default)

    override fun observeCompletions(): Flow<List<HabitCompletion>> =
        dao
            .observeCompletions()
            .distinctUntilChanged()
            .map { completions -> completions.map(CompletionEntity::toCompletion) }
            .flowOn(Dispatchers.Default)

    override suspend fun getHabit(id: Uuid): Habit? =
        dao.findHabit(id.toString())?.toHabit()?.takeUnless(Habit::isDeleted)

    override suspend fun saveHabit(habit: Habit) =
        database.withWriteTransaction {
            val stored = dao.findHabit(habit.id.toString())?.toHabit()
            dao.upsertHabit(habit.replacing(stored).toEntity())
        }

    override suspend fun archiveHabit(
        id: Uuid,
        at: Instant,
    ) = database.updateHabit(id) { it.archive(at) }

    override suspend fun unarchiveHabit(
        id: Uuid,
        at: Instant,
    ) = database.updateHabit(id) { it.unarchive(at) }

    override suspend fun deleteHabit(
        id: Uuid,
        at: Instant,
    ) = database.updateHabit(id) { it.delete(at) }

    override suspend fun reorderHabits(
        orderedIds: List<Uuid>,
        at: Instant,
    ) {
        database.withWriteTransaction {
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
        database
            .updateDay(habitId, date) { habit ->
                recordCompletion(habit = habit, date = date, value = value, note = note, at = at)
            }.single()

    override suspend fun addOneTowardGoal(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        database
            .updateDay(habitId, date) { habit ->
                addOneTowardGoal(habit = habit, date = date, at = at)
            }.isNotEmpty()

    override suspend fun toggleBooleanCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        database
            .updateDay(habitId, date) { habit ->
                toggleBooleanCompletion(habit = habit, date = date, at = at)
            }.any { it.deletedAt == null }

    override suspend fun undoLatestCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant,
    ): Boolean =
        database
            .updateDay(habitId, date) { habit ->
                undoLatestCompletion(habit = habit, date = date, at = at)
            }.isNotEmpty()

    override suspend fun replaceDay(
        habitId: Uuid,
        date: LocalDate,
        total: Fixed,
        note: String?,
        at: Instant,
    ) {
        database.updateDay(habitId, date) { habit ->
            replaceDay(habit = habit, date = date, total = total, note = note, at = at)
        }
    }

    override suspend fun exportData(): HabitData = database.withReadTransaction { dao.findAll() }

    override suspend fun importData(data: HabitData) =
        database.withWriteTransaction {
            val changes = dao.findAll().changesFrom(data)
            dao.upsertHabits(changes.habits.map(Habit::toEntity))
            dao.upsertCompletions(changes.completions.map(HabitCompletion::toEntity))
        }
}

private suspend fun HabitDao.findAll(): HabitData =
    HabitData(
        habits = findAllHabits().map(HabitEntity::toHabit),
        completions = findAllCompletions().map(CompletionEntity::toCompletion),
    )

private suspend fun DailyCommitDatabase.updateHabit(
    id: Uuid,
    transform: (Habit) -> Habit,
) {
    val dao = habitDao()
    withWriteTransaction {
        val habit = dao.findHabit(id.toString())?.toHabit()
        if (habit != null) dao.upsertHabit(transform(habit).toEntity())
    }
}

/** Applies [transform] to all entries of one day and returns the entries it added or changed. */
private suspend fun DailyCommitDatabase.updateDay(
    habitId: Uuid,
    date: LocalDate,
    transform: List<HabitCompletion>.(Habit) -> List<HabitCompletion>,
): List<HabitCompletion> {
    val dao = habitDao()
    return withWriteTransaction {
        val habit =
            dao.findHabit(habitId.toString())?.toHabit()?.takeUnless(Habit::isDeleted)
                ?: throw NoSuchElementException("Habit not found: $habitId")
        val before = dao.findCompletions(habitId.toString(), date.toString()).map(CompletionEntity::toCompletion)
        val changed = before.transform(habit) - before.toSet()
        dao.upsertCompletions(changed.map(HabitCompletion::toEntity))
        changed
    }
}
