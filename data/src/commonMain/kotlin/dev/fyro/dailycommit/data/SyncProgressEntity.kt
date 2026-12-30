package dev.fyro.dailycommit.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import dev.fyro.dailycommit.repository.SyncProgress
import kotlin.uuid.Uuid

/** Stored form of the [SyncProgress] with one paired device. */
@Entity(tableName = "sync_progress")
internal data class SyncProgressEntity(
    @PrimaryKey val deviceId: Uuid,
    val sentRevision: Long,
    val receivedRevision: Long,
    val checkpoint: Uuid?,
)

internal fun SyncProgress.toEntity(deviceId: Uuid): SyncProgressEntity =
    SyncProgressEntity(
        deviceId = deviceId,
        sentRevision = sentRevision,
        receivedRevision = receivedRevision,
        checkpoint = checkpoint,
    )

internal fun SyncProgressEntity.toSyncProgress(): SyncProgress =
    SyncProgress(sentRevision = sentRevision, receivedRevision = receivedRevision, checkpoint = checkpoint)
