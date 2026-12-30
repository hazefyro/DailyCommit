package dev.fyro.dailycommit.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalTime
import kotlin.uuid.Uuid

private const val FREQUENCY_DAILY = "daily"
private const val FREQUENCY_WEEKLY = "weekly"
private const val FREQUENCY_NONE = "none"

/**
 * Stored form of a [Habit].
 *
 * [type], [icon] and [color] hold enum names, so renaming one of those entries needs a migration.
 */
@Entity(tableName = "habits")
internal data class HabitEntity(
    @PrimaryKey val id: Uuid,
    val name: String,
    val type: String,
    val targetRaw: Long,
    val unit: String?,
    val frequency: String,
    val weeklyTimes: Int?,
    val description: String?,
    val icon: String,
    val color: String,
    /** Local time such as 20:00. */
    val reminderTime: String?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long?,
    val deletedAt: Long?,
    /** See [HabitDao.findLastRevision]. */
    val revision: Long,
)

internal fun Habit.toEntity(revision: Long): HabitEntity =
    HabitEntity(
        id = id,
        name = name,
        type = type.name,
        targetRaw = targetValue.raw,
        unit = unit,
        frequency =
            when (frequency) {
                HabitFrequency.Daily -> FREQUENCY_DAILY
                is HabitFrequency.Weekly -> FREQUENCY_WEEKLY
                HabitFrequency.None -> FREQUENCY_NONE
            },
        weeklyTimes = (frequency as? HabitFrequency.Weekly)?.times,
        description = description,
        icon = icon.name,
        color = color.name,
        reminderTime = reminderTime?.toString(),
        sortOrder = sortOrder,
        createdAt = createdAt.toEpochNanoseconds(),
        updatedAt = updatedAt.toEpochNanoseconds(),
        archivedAt = archivedAt?.toEpochNanoseconds(),
        deletedAt = deletedAt?.toEpochNanoseconds(),
        revision = revision,
    )

internal fun HabitEntity.toHabit(): Habit =
    Habit(
        id = id,
        name = name,
        type = HabitType.valueOf(type),
        targetValue = Fixed(targetRaw),
        unit = unit,
        frequency =
            when (frequency) {
                FREQUENCY_DAILY -> HabitFrequency.Daily
                FREQUENCY_WEEKLY -> HabitFrequency.Weekly(checkNotNull(weeklyTimes) { "Missing weekly times: $id" })
                FREQUENCY_NONE -> HabitFrequency.None
                else -> error("Unknown habit frequency: $frequency")
            },
        description = description,
        icon = HabitIcon.valueOf(icon),
        color = HabitColor.valueOf(color),
        reminderTime = reminderTime?.let(LocalTime::parse),
        sortOrder = sortOrder,
        createdAt = instantOfEpochNanoseconds(createdAt),
        updatedAt = instantOfEpochNanoseconds(updatedAt),
        archivedAt = archivedAt?.let(::instantOfEpochNanoseconds),
        deletedAt = deletedAt?.let(::instantOfEpochNanoseconds),
    )
