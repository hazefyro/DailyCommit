package dev.fyro.dailycommit.repository

import kotlin.uuid.Uuid

/** A device that may sync with this one. */
data class PairedDevice(
    val id: Uuid,
    /** Only a hash of its key, so that nobody can connect with what is stored here. */
    val keyHash: String,
    val checkpoints: SyncCheckpoints = SyncCheckpoints(),
)

/**
 * The checkpoints that a device can still have.
 *
 * Each exchange ends with a new random checkpoint, saved here and on the other device. If the other device shows
 * one that is not here, this database was replaced by an older copy, and the stored progress says nothing about it.
 * The [confirmed] one stays valid until the device shows the [issued] one, because the answer may have been lost.
 */
data class SyncCheckpoints(
    val confirmed: Uuid? = null,
    val issued: Uuid? = null,
)

/**
 * The devices that may sync with this one. It has to be stored in the same database as the habits: only then does an
 * older copy of the habits also have older checkpoints.
 */
interface PairedDeviceRepository {
    suspend fun addDevice(device: PairedDevice)

    suspend fun findDevice(keyHash: String): PairedDevice?

    /** Changes nothing when the device was removed. */
    suspend fun saveCheckpoints(
        deviceId: Uuid,
        checkpoints: SyncCheckpoints,
    )
}
