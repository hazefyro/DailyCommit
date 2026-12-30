package dev.fyro.dailycommit.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

private const val HABITS = "SELECT * FROM habits WHERE deletedAt IS NULL ORDER BY createdAt, id"
private const val DAILY_TOTALS =
    "SELECT habitId, date, SUM(valueRaw) AS totalRaw FROM completions WHERE deletedAt IS NULL GROUP BY habitId, date"

/**
 * Ordering by creation time and then id gives the order in which rows were added, because the ids are UUIDv7.
 * Only the id of a corrected day is calculated, but later entries of that day also have a later creation time.
 */
@Suppress("TooManyFunctions")
@Dao
internal interface HabitDao {
    @Query(HABITS)
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query(HABITS)
    suspend fun findHabits(): List<HabitEntity>

    @Query(DAILY_TOTALS)
    fun observeDailyTotals(): Flow<List<DailyTotalRow>>

    @Query(DAILY_TOTALS)
    suspend fun findDailyTotals(): List<DailyTotalRow>

    /** Also returns a soft-deleted habit. */
    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun findHabit(id: Uuid): HabitEntity?

    /** Also returns soft-deleted entries. */
    @Query("SELECT * FROM completions WHERE habitId = :habitId AND date = :date ORDER BY createdAt, id")
    suspend fun findCompletions(
        habitId: Uuid,
        date: LocalDate,
    ): List<CompletionEntity>

    /** Also returns soft-deleted habits. */
    @Query("SELECT * FROM habits ORDER BY createdAt, id")
    suspend fun findAllHabits(): List<HabitEntity>

    /** Also returns soft-deleted entries. */
    @Query("SELECT * FROM completions ORDER BY createdAt, id")
    suspend fun findAllCompletions(): List<CompletionEntity>

    /**
     * The highest revision in the database, or zero when it is empty. Each saved record gets the next one, in the
     * transaction that saves it. Revisions are never used twice, because rows are only soft-deleted.
     */
    @Query(
        "SELECT MAX(IFNULL((SELECT MAX(revision) FROM habits), 0), " +
            "IFNULL((SELECT MAX(revision) FROM completions), 0))",
    )
    suspend fun findLastRevision(): Long

    /** Also returns soft-deleted habits. */
    @Query("SELECT * FROM habits WHERE revision > :revision ORDER BY revision LIMIT :limit")
    suspend fun findHabitsAfter(
        revision: Long,
        limit: Int,
    ): List<HabitEntity>

    /** Also returns soft-deleted entries. */
    @Query("SELECT * FROM completions WHERE revision > :revision ORDER BY revision LIMIT :limit")
    suspend fun findCompletionsAfter(
        revision: Long,
        limit: Int,
    ): List<CompletionEntity>

    @Query("SELECT * FROM sync_progress WHERE deviceId = :deviceId")
    suspend fun findSyncProgress(deviceId: Uuid): SyncProgressEntity?

    @Upsert
    suspend fun upsertSyncProgress(progress: SyncProgressEntity)

    @Upsert
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Upsert
    suspend fun upsertCompletions(completions: List<CompletionEntity>)
}
