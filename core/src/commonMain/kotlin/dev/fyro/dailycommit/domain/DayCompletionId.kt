package dev.fyro.dailycommit.domain

import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

// The day goes above the version field, where a UUIDv7 keeps its creation time.
private const val DAY_SHIFT = 16
private const val VERSION_MASK = 0xF000L
private const val CUSTOM_VERSION = 0x8000L

/**
 * The ID of the entry that holds the corrected value of a day. Every device calculates the same one, so two
 * corrections of the same day meet in one record instead of adding up.
 *
 * It is the ID of the habit with the day mixed in, marked as UUIDv8 (custom content), so it never equals the
 * random UUIDv7 of an added entry. The calculation must never change: stored data depends on it.
 */
internal fun dayCompletionId(
    habitId: Uuid,
    date: LocalDate,
): Uuid =
    habitId.toLongs { mostSignificantBits, leastSignificantBits ->
        val withDay = mostSignificantBits xor (date.toEpochDays() shl DAY_SHIFT)
        Uuid.fromLongs(withDay and VERSION_MASK.inv() or CUSTOM_VERSION, leastSignificantBits)
    }
