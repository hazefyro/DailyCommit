package dev.fyro.dailycommit.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

/**
 * Stored form of a [HabitCompletion].
 *
 * There is no foreign key on purpose: import and sync may deliver an entry before its habit.
 */
@Entity(
    tableName = "completions",
    // The first one holds everything that HabitDao.observeDailyTotals needs, so it never reads the rows themselves.
    indices = [Index("habitId", "date", "deletedAt", "valueRaw"), Index("revision")],
)
internal data class CompletionEntity(
    @PrimaryKey val id: Uuid,
    val habitId: Uuid,
    val valueRaw: Long,
    val date: LocalDate,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    /** See [HabitDao.findLastRevision]. */
    val revision: Long,
)

/** The sum of all entries of one habit on one day. */
internal data class DailyTotalRow(
    val habitId: Uuid,
    val date: LocalDate,
    val totalRaw: Long,
)

internal fun HabitCompletion.toEntity(revision: Long): CompletionEntity =
    CompletionEntity(
        id = id,
        habitId = habitId,
        valueRaw = value.raw,
        date = date,
        note = note,
        createdAt = createdAt.toEpochNanoseconds(),
        updatedAt = updatedAt.toEpochNanoseconds(),
        deletedAt = deletedAt?.toEpochNanoseconds(),
        revision = revision,
    )

internal fun CompletionEntity.toCompletion(): HabitCompletion =
    HabitCompletion(
        id = id,
        habitId = habitId,
        value = Fixed(valueRaw),
        date = date,
        note = note,
        createdAt = instantOfEpochNanoseconds(createdAt),
        updatedAt = instantOfEpochNanoseconds(updatedAt),
        deletedAt = deletedAt?.let(::instantOfEpochNanoseconds),
    )
