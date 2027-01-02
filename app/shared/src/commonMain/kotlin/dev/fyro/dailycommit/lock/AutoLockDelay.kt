package dev.fyro.dailycommit.lock

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** How long the app stays open after the user left it. The settings store the names. */
enum class AutoLockDelay(
    val duration: Duration,
) {
    IMMEDIATELY(Duration.ZERO),
    ONE_MINUTE(1.minutes),
    FIVE_MINUTES(5.minutes),
    FIFTEEN_MINUTES(15.minutes),
    THIRTY_MINUTES(30.minutes),
    ONE_HOUR(1.hours),
}
