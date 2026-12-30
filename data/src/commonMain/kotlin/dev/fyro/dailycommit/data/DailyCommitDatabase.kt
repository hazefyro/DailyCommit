package dev.fyro.dailycommit.data

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_NAME = "dailycommit.db"

@Database(
    entities = [HabitEntity::class, CompletionEntity::class, SyncProgressEntity::class, PairedDeviceEntity::class],
    version = 5,
    autoMigrations = [
        // Adds habits.reminderTime.
        AutoMigration(from = 1, to = 2),
        // Adds deletedAt and valueRaw to the index of completions.
        AutoMigration(from = 2, to = 3),
        // Adds paired_devices and sync_progress.checkpoint.
        AutoMigration(from = 4, to = 5),
    ],
)
@ColumnTypeConverters(CompactConverters::class)
@ConstructedBy(DailyCommitDatabaseConstructor::class)
internal abstract class DailyCommitDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    abstract fun pairedDeviceDao(): PairedDeviceDao
}

// Room generates the actual objects for each target.
@Suppress("KotlinNoActualForExpect")
internal expect object DailyCommitDatabaseConstructor : RoomDatabaseConstructor<DailyCommitDatabase> {
    override fun initialize(): DailyCommitDatabase
}

/** Settings shared by every platform. All database work runs on [Dispatchers.IO]. */
internal fun RoomDatabase.Builder<DailyCommitDatabase>.buildDailyCommitDatabase(
    driver: SQLiteDriver = BundledSQLiteDriver(),
): DailyCommitDatabase =
    setDriver(driver)
        .addMigrations(MigrationFrom3To4)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
