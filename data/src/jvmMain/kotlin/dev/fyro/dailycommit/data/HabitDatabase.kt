package dev.fyro.dailycommit.data

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.PairedDeviceRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.file.Path

/**
 * The habits stored in a [directory], which has to exist.
 *
 * Create it once for each directory: two instances would not see each other's changes.
 */
class HabitDatabase(
    directory: Path,
) : AutoCloseable {
    val file: Path = directory.resolve(DATABASE_NAME)

    private val database =
        Room
            .databaseBuilder<DailyCommitDatabase>(name = file.toString())
            .buildDailyCommitDatabase()
    private val roomRepository = RoomHabitRepository(database)
    val repository: HabitRepository = roomRepository

    /** The devices that may sync with these habits. */
    val pairedDevices: PairedDeviceRepository = RoomPairedDeviceRepository(database)

    /**
     * Opens the file, and returns false if it is damaged or comes from a newer version of the app.
     *
     * Check it before showing the habits: they would look deleted. The file stays as it was.
     */
    suspend fun canOpen(): Boolean =
        try {
            repository.getHabits()
            true
        } catch (_: SQLiteException) {
            false
        } catch (_: IllegalStateException) {
            // Room cannot go back to an older version. A cancelled coroutine throws the same type.
            currentCoroutineContext().ensureActive()
            false
        }

    /** Waits until every change that has started is saved. Call it before the process ends. */
    suspend fun finishWrites() = roomRepository.finishWrites()

    /** Releases the file, which Windows does not delete while it is open. The end of the process does the same. */
    override fun close() = database.close()
}
