package dev.fyro.dailycommit.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlin.uuid.Uuid

@Dao
internal interface PairedDeviceDao {
    @Insert
    suspend fun insertDevice(device: PairedDeviceEntity)

    @Query("SELECT * FROM paired_devices WHERE keyHash = :keyHash")
    suspend fun findDevice(keyHash: String): PairedDeviceEntity?

    @Query("UPDATE paired_devices SET confirmedCheckpoint = :confirmed, issuedCheckpoint = :issued WHERE id = :id")
    suspend fun updateCheckpoints(
        id: Uuid,
        confirmed: Uuid?,
        issued: Uuid?,
    )
}
