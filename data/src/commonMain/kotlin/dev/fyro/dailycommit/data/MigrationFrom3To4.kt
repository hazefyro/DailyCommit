package dev.fyro.dailycommit.data

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Stores ids as bytes and dates as numbers, gives every record a revision, and adds sync_progress.
 *
 * SQLite cannot change the type of a column, so both tables are copied. A value that cannot be converted becomes
 * NULL, which the new columns reject: the migration then fails as a whole and the old data stays.
 */
internal object MigrationFrom3To4 : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.replaceTable(
            name = "habits",
            columns =
                "`id` BLOB NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `targetRaw` INTEGER NOT NULL, " +
                    "`unit` TEXT, `frequency` TEXT NOT NULL, `weeklyTimes` INTEGER, `description` TEXT, " +
                    "`icon` TEXT NOT NULL, `color` TEXT NOT NULL, `reminderTime` TEXT, `sortOrder` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `archivedAt` INTEGER, " +
                    "`deletedAt` INTEGER, `revision` INTEGER NOT NULL, PRIMARY KEY(`id`)",
            values =
                "${bytesOf("id")}, name, type, targetRaw, unit, frequency, weeklyTimes, description, icon, color, " +
                    "reminderTime, sortOrder, createdAt, updatedAt, archivedAt, deletedAt, $ROW_NUMBER",
        )
        connection.replaceTable(
            name = "completions",
            columns =
                "`id` BLOB NOT NULL, `habitId` BLOB NOT NULL, `valueRaw` INTEGER NOT NULL, `date` INTEGER NOT NULL, " +
                    "`note` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`revision` INTEGER NOT NULL, PRIMARY KEY(`id`)",
            values =
                "${bytesOf("id")}, ${bytesOf("habitId")}, valueRaw, unixepoch(date) / $SECONDS_PER_DAY, note, " +
                    "createdAt, updatedAt, deletedAt, (SELECT COUNT(*) FROM habits) + $ROW_NUMBER",
        )
        connection.execSQL(
            "CREATE INDEX `index_completions_habitId_date_deletedAt_valueRaw` " +
                "ON `completions` (`habitId`, `date`, `deletedAt`, `valueRaw`)",
        )
        connection.execSQL("CREATE INDEX `index_completions_revision` ON `completions` (`revision`)")
        connection.execSQL(
            "CREATE TABLE `sync_progress` (`deviceId` BLOB NOT NULL, `sentRevision` INTEGER NOT NULL, " +
                "`receivedRevision` INTEGER NOT NULL, PRIMARY KEY(`deviceId`))",
        )
    }
}

private const val SECONDS_PER_DAY = 86_400
private const val ROW_NUMBER = "ROW_NUMBER() OVER (ORDER BY createdAt, id)"

private fun bytesOf(idColumn: String) = "unhex(replace($idColumn, '-', ''))"

private fun SQLiteConnection.replaceTable(
    name: String,
    columns: String,
    values: String,
) {
    execSQL("CREATE TABLE `new_$name` ($columns)")
    execSQL("INSERT INTO `new_$name` SELECT $values FROM `$name`")
    execSQL("DROP TABLE `$name`")
    execSQL("ALTER TABLE `new_$name` RENAME TO `$name`")
}
