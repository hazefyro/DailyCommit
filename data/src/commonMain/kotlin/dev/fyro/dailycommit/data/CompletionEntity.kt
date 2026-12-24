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
    // Holds everything that HabitDao.observeDailyTotals needs, so that it never reads the rows themselves.
    indices = [Index("habitId", "date", "deletedAt", "valueRaw")],
)
internal data class CompletionEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val valueRaw: Long,
    val date: String,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

/** The sum of all entries of one habit on one day. */
internal data class DailyTotalRow(
    val habitId: String,
    val date: String,
    val totalRaw: Long,
)

internal fun HabitCompletion.toEntity(): CompletionEntity =
    CompletionEntity(
        id = id.toString(),
        habitId = habitId.toString(),
        valueRaw = value.raw,
        date = date.toString(),
        note = note,
        createdAt = createdAt.toEpochNanoseconds(),
        updatedAt = updatedAt.toEpochNanoseconds(),
        deletedAt = deletedAt?.toEpochNanoseconds(),
    )

internal fun CompletionEntity.toCompletion(): HabitCompletion =
    HabitCompletion(
        id = Uuid.parse(id),
        habitId = Uuid.parse(habitId),
        value = Fixed(valueRaw),
        date = LocalDate.parse(date),
        note = note,
        createdAt = instantOfEpochNanoseconds(createdAt),
        updatedAt = instantOfEpochNanoseconds(updatedAt),
        deletedAt = deletedAt?.let(::instantOfEpochNanoseconds),
    )
