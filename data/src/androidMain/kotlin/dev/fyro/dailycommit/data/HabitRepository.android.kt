package dev.fyro.dailycommit.data

import android.content.Context
import androidx.room3.Room
import dev.fyro.dailycommit.repository.HabitRepository

/**
 * Opens the repository stored in the app's private files.
 *
 * Create it once per process: two instances would not see each other's changes.
 */
fun createHabitRepository(context: Context): HabitRepository =
    RoomHabitRepository(
        Room
            .databaseBuilder<DailyCommitDatabase>(context.applicationContext, DATABASE_NAME)
            .buildDailyCommitDatabase(),
    )
