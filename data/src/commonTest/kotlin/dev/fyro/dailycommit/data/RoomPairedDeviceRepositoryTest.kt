package dev.fyro.dailycommit.data

import androidx.room3.Room
import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.repository.SyncCheckpoints
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class RoomPairedDeviceRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder<DailyCommitDatabase>().buildDailyCommitDatabase()
    private val repository = RoomPairedDeviceRepository(database)

    @AfterTest
    fun closeDatabase() = database.close()

    @Test
    fun findsADeviceByItsKeyAndKeepsItsCheckpoints() =
        runTest {
            val phone = PairedDevice(id = Uuid.random(), keyHash = "a1")
            val tablet = PairedDevice(id = Uuid.random(), keyHash = "b2")
            repository.addDevice(phone)
            repository.addDevice(tablet)
            val checkpoints = SyncCheckpoints(confirmed = Uuid.random(), issued = Uuid.random())

            repository.saveCheckpoints(phone.id, checkpoints)

            assertEquals(phone.copy(checkpoints = checkpoints), repository.findDevice("a1"))
            assertEquals(tablet, repository.findDevice("b2"))
            assertNull(repository.findDevice("c3"))
        }

    @Test
    fun savingCheckpointsDoesNotAddADevice() =
        runTest {
            repository.saveCheckpoints(Uuid.random(), SyncCheckpoints(issued = Uuid.random()))

            assertNull(database.pairedDeviceDao().findDevice(""))
        }
}
