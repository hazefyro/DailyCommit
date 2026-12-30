package dev.fyro.dailycommit.data

import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.repository.PairedDeviceRepository
import dev.fyro.dailycommit.repository.SyncCheckpoints
import kotlin.uuid.Uuid

internal class RoomPairedDeviceRepository(
    database: DailyCommitDatabase,
) : PairedDeviceRepository {
    private val dao = database.pairedDeviceDao()

    override suspend fun addDevice(device: PairedDevice) = dao.insertDevice(device.toEntity())

    override suspend fun findDevice(keyHash: String): PairedDevice? = dao.findDevice(keyHash)?.toPairedDevice()

    override suspend fun saveCheckpoints(
        deviceId: Uuid,
        checkpoints: SyncCheckpoints,
    ) = dao.updateCheckpoints(id = deviceId, confirmed = checkpoints.confirmed, issued = checkpoints.issued)
}
