package dev.fyro.dailycommit.data

import androidx.room3.Room
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.HabitRepositoryContract
import kotlin.test.AfterTest

class RoomHabitRepositoryTest : HabitRepositoryContract() {
    private val database = Room.inMemoryDatabaseBuilder<DailyCommitDatabase>().buildDailyCommitDatabase()

    override fun createEmptyRepository(): HabitRepository = RoomHabitRepository(database)

    @AfterTest
    fun closeDatabase() = database.close()
}
