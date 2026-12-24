package dev.fyro.dailycommit.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

private const val HABITS = "SELECT * FROM habits WHERE deletedAt IS NULL ORDER BY createdAt, id"
private const val DAILY_TOTALS =
    "SELECT habitId, date, SUM(valueRaw) AS totalRaw FROM completions WHERE deletedAt IS NULL GROUP BY habitId, date"

/**
 * Ordering by creation time and then id gives the order in which rows were added, because the ids are UUIDv7.
 * Only the id of a corrected day is calculated, but later entries of that day also have a later creation time.
 */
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
    suspend fun findHabit(id: String): HabitEntity?

    /** Also returns soft-deleted entries. */
    @Query("SELECT * FROM completions WHERE habitId = :habitId AND date = :date ORDER BY createdAt, id")
    suspend fun findCompletions(
        habitId: String,
        date: String,
    ): List<CompletionEntity>

    /** Also returns soft-deleted habits. */
    @Query("SELECT * FROM habits ORDER BY createdAt, id")
    suspend fun findAllHabits(): List<HabitEntity>

    /** Also returns soft-deleted entries. */
    @Query("SELECT * FROM completions ORDER BY createdAt, id")
    suspend fun findAllCompletions(): List<CompletionEntity>

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Upsert
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Upsert
    suspend fun upsertCompletions(completions: List<CompletionEntity>)
}
