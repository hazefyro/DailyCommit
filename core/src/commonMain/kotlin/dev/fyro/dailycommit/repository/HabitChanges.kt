package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.backup.HabitData
import kotlin.uuid.Uuid

/**
 * Records that changed after a revision, in the order they were saved. Asking for the changes after [lastRevision]
 * continues exactly where these end, and [hasMore] tells that there already are some.
 *
 * Every saved record gets the next revision, a number that means something only in the repository it comes from.
 */
data class HabitChanges(
    val data: HabitData,
    val lastRevision: Long,
    val hasMore: Boolean = false,
)

/** How far this device and another one have exchanged their changes. */
data class SyncProgress(
    /** The other device has everything up to this revision of this device. */
    val sentRevision: Long = 0,
    /** This device has everything up to this revision of the other device. */
    val receivedRevision: Long = 0,
    /** What the other device calls this moment, see [SyncCheckpoints]. Null before the first exchange. */
    val checkpoint: Uuid? = null,
)
