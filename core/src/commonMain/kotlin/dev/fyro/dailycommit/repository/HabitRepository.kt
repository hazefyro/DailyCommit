package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.changesFrom
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Persistence boundary for habits and their completion history.
 *
 * Implementations may store data in memory, in a local database (SQLDelight, Room, IndexedDB),
 * or behind a sync-aware store without changing UI or state-holder code.
 */
@Suppress("TooManyFunctions")
interface HabitRepository {
    /** Emits all non-deleted habits (active and archived) whenever habits change. */
    fun observeHabits(): Flow<List<Habit>>

    /**
     * Emits the daily totals of every habit that has an entry whenever they change. Soft-deleted entries do not
     * count. An observer that joins others may first see the totals from just before the latest change.
     */
    fun observeDailyTotals(): Flow<Map<Uuid, DailyTotals>>

    /** Returns what [observeHabits] emits, always with the latest change. */
    suspend fun getHabits(): List<Habit>

    /** Returns what [observeDailyTotals] emits, always with the latest change. */
    suspend fun getDailyTotals(): Map<Uuid, DailyTotals>

    /** Returns the non-deleted completions of [habitId] on [date], the earliest created first. */
    suspend fun getCompletions(
        habitId: Uuid,
        date: LocalDate,
    ): List<HabitCompletion>

    /** Returns a non-deleted habit by [id], or null if missing or soft-deleted. */
    suspend fun getHabit(id: Uuid): Habit?

    /**
     * Inserts a new habit or replaces an existing habit with the same [Habit.id], as described in
     * [Habit.replacing]. A deleted habit stays deleted.
     */
    suspend fun saveHabit(habit: Habit)

    /** Soft-archives an active habit if present. */
    suspend fun archiveHabit(
        id: Uuid,
        at: Instant = Clock.System.now(),
    )

    /** Restores an archived habit if present. */
    suspend fun unarchiveHabit(
        id: Uuid,
        at: Instant = Clock.System.now(),
    )

    /** Soft-deletes a habit if present. */
    suspend fun deleteHabit(
        id: Uuid,
        at: Instant = Clock.System.now(),
    )

    /** Saves a new display order for active habits in one operation. */
    suspend fun reorderHabits(
        orderedIds: List<Uuid>,
        at: Instant = Clock.System.now(),
    )

    /** Records a new completion entry for an active habit on [date]. */
    suspend fun recordCompletion(
        habitId: Uuid,
        date: LocalDate,
        value: Fixed = Fixed.ONE,
        note: String? = null,
        at: Instant = Clock.System.now(),
    ): HabitCompletion

    /**
     * Adds one to a [dev.fyro.dailycommit.model.HabitType.COUNT] habit on [date], unless its daily target is
     * already met. The check and the change are one operation, so quick repeated calls cannot pass the target.
     *
     * @return true if an entry was added, false if the target was already met.
     */
    suspend fun addOneTowardGoal(
        habitId: Uuid,
        date: LocalDate,
        at: Instant = Clock.System.now(),
    ): Boolean

    /**
     * Toggles the completion state of a [dev.fyro.dailycommit.model.HabitType.BOOLEAN] habit on [date].
     *
     * @return true if the habit is now completed on [date], false if it was toggled off.
     */
    suspend fun toggleBooleanCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant = Clock.System.now(),
    ): Boolean

    /**
     * Soft-deletes the most recent active completion for [habitId] on [date].
     *
     * @return true if an active completion was undone, false if none existed.
     */
    suspend fun undoLatestCompletion(
        habitId: Uuid,
        date: LocalDate,
        at: Instant = Clock.System.now(),
    ): Boolean

    /**
     * Replaces all entries of [habitId] on [date] with a single one in one operation. The replaced entries are
     * soft-deleted. A [total] of zero clears the day, which also drops the [note].
     */
    suspend fun replaceDay(
        habitId: Uuid,
        date: LocalDate,
        total: Fixed,
        note: String? = null,
        at: Instant = Clock.System.now(),
    )

    /** Returns everything, including archived and soft-deleted records. */
    suspend fun exportData(): HabitData

    /**
     * Merges [data] by ID in one operation, with the rules of [changesFrom]. Importing the same data again
     * changes nothing.
     */
    suspend fun importData(data: HabitData)

    /**
     * Returns the first [limit] records saved after [revision], including archived and soft-deleted ones. Zero starts
     * with the first record. Saving a record without changing it does not count.
     */
    suspend fun getChanges(
        revision: Long,
        limit: Int = Int.MAX_VALUE,
    ): HabitChanges

    /** Returns how far the changes were exchanged with [deviceId]. A device that is not known starts at zero. */
    suspend fun getSyncProgress(deviceId: Uuid): SyncProgress

    /** Save it only after the records it describes are stored on the device that received them. */
    suspend fun saveSyncProgress(
        deviceId: Uuid,
        progress: SyncProgress,
    )
}
