package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.backup.HabitData

/**
 * Records that changed after a revision, in the order they were saved, and the [lastRevision] of the repository
 * when they were read. Asking for the changes after [lastRevision] continues exactly where these end.
 *
 * Every saved record gets the next revision, a number that means something only in the repository it comes from.
 */
data class HabitChanges(
    val data: HabitData,
    val lastRevision: Long,
)

/** How far this device and another one have exchanged their changes. */
data class SyncProgress(
    /** The other device has everything up to this revision of this device. */
    val sentRevision: Long = 0,
    /** This device has everything up to this revision of the other device. */
    val receivedRevision: Long = 0,
)
