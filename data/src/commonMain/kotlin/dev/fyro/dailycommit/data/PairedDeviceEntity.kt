package dev.fyro.dailycommit.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.repository.SyncCheckpoints
import kotlin.uuid.Uuid

/** Stored form of a [PairedDevice]. */
@Entity(tableName = "paired_devices", indices = [Index("keyHash", unique = true)])
internal data class PairedDeviceEntity(
    @PrimaryKey val id: Uuid,
    val keyHash: String,
    val confirmedCheckpoint: Uuid?,
    val issuedCheckpoint: Uuid?,
)

internal fun PairedDevice.toEntity(): PairedDeviceEntity =
    PairedDeviceEntity(
        id = id,
        keyHash = keyHash,
        confirmedCheckpoint = checkpoints.confirmed,
        issuedCheckpoint = checkpoints.issued,
    )

internal fun PairedDeviceEntity.toPairedDevice(): PairedDevice =
    PairedDevice(
        id = id,
        keyHash = keyHash,
        checkpoints = SyncCheckpoints(confirmed = confirmedCheckpoint, issued = issuedCheckpoint),
    )
