package dev.fyro.dailycommit.model

import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

/**
 * The update time for a change made at this moment to a record last updated at [previous]. It is always later,
 * also when the clock of the device is behind, so the change wins over the version it replaces.
 */
internal fun Instant.asUpdateAfter(previous: Instant): Instant = maxOf(this, previous + 1.nanoseconds)
