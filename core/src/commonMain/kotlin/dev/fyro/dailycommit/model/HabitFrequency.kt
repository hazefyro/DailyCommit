package dev.fyro.dailycommit.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * How often a habit is meant to be done. Weeks start on Monday.
 * Do not change the serial names without a persistence migration.
 */
@Serializable
sealed interface HabitFrequency {
    /** Expected every day. */
    @Serializable
    @SerialName("daily")
    data object Daily : HabitFrequency

    /** Expected on any [times] days of a week. */
    @Serializable
    @SerialName("weekly")
    data class Weekly(
        val times: Int,
    ) : HabitFrequency {
        init {
            require(times in TIMES_RANGE) { "HabitFrequency weekly times must be in $TIMES_RANGE." }
        }

        companion object {
            val TIMES_RANGE: IntRange = 1..7
        }
    }

    /** Tracked whenever it happens, without a goal. */
    @Serializable
    @SerialName("none")
    data object None : HabitFrequency
}
