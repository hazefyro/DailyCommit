package dev.fyro.dailycommit.data

import androidx.room3.Room
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.HabitRepositoryContract
import kotlin.test.AfterTest

class RoomHabitRepositoryTest : HabitRepositoryContract() {
    private val databases = mutableListOf<DailyCommitDatabase>()

    override fun createEmptyRepository(): HabitRepository {
        val database = Room.inMemoryDatabaseBuilder<DailyCommitDatabase>().buildDailyCommitDatabase()
        databases += database
        return RoomHabitRepository(database)
    }

    @AfterTest
    fun closeDatabases() = databases.forEach(DailyCommitDatabase::close)
}
