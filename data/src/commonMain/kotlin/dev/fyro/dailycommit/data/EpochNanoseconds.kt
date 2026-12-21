package dev.fyro.dailycommit.data

import kotlin.time.Instant

private const val NANOS_PER_SECOND = 1_000_000_000L

// Whole seconds whose nanoseconds always fit in a Long: years 1677 to 2262.
private val STORABLE_SECONDS = Long.MIN_VALUE / NANOS_PER_SECOND..<Long.MAX_VALUE / NANOS_PER_SECOND

/** Full precision in one sortable number, so entries keep their order in SQL. */
internal fun Instant.toEpochNanoseconds(): Long {
    require(epochSeconds in STORABLE_SECONDS) { "Timestamp out of supported range: $this" }
    return epochSeconds * NANOS_PER_SECOND + nanosecondsOfSecond
}

internal fun instantOfEpochNanoseconds(value: Long): Instant =
    Instant.fromEpochSeconds(value.floorDiv(NANOS_PER_SECOND), value.mod(NANOS_PER_SECOND))
