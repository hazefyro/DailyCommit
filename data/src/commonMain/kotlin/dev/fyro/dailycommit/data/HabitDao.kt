package dev.fyro.dailycommit.data

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** Ids are UUIDv7, so ordering by creation time and then id gives the order in which rows were added. */
@Dao
internal interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAt IS NULL ORDER BY createdAt, id")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM completions WHERE deletedAt IS NULL ORDER BY createdAt, id")
    fun observeCompletions(): Flow<List<CompletionEntity>>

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
