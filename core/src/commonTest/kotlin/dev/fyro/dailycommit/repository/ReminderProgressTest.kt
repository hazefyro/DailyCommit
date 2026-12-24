package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderProgressTest {
    private val today = LocalDate(2026, 12, 21)

    @Test
    fun readsTheHistoryOnlyWhileAHabitHasAReminder() =
        runTest(UnconfinedTestDispatcher()) {
            val habit = Habit(name = "Read")
            val entry = HabitCompletion(habitId = habit.id, date = today)
            var historyReads = 0
            var oneTimeReads = 0
            val stored = InMemoryHabitRepository(listOf(habit), listOf(entry))
            val repository =
                object : HabitRepository by stored {
                    override fun observeDailyTotals(): Flow<Map<Uuid, DailyTotals>> =
                        stored.observeDailyTotals().onStart { historyReads++ }

                    override suspend fun getDailyTotals(): Map<Uuid, DailyTotals> =
                        stored.getDailyTotals().also { oneTimeReads++ }
                }
            val seen = mutableListOf<ReminderProgress>()
            backgroundScope.launch { repository.observeReminderProgress().collect { seen += it } }

            repository.recordCompletion(habit.id, today)
            assertEquals(listOf(ReminderProgress(listOf(habit), emptyMap())), seen)
            assertEquals(seen.last(), repository.getReminderProgress())
            assertEquals(0, historyReads + oneTimeReads)

            val reminded = habit.edit(reminderTime = LocalTime(20, 0))
            repository.saveHabit(reminded)
            repository.recordCompletion(habit.id, today)
            assertEquals(
                ReminderProgress(listOf(reminded), mapOf(habit.id to mapOf(today to Fixed.of(3)))),
                seen.last(),
            )
            assertEquals(1, historyReads)
            assertEquals(seen.last(), repository.getReminderProgress())
            assertEquals(1, oneTimeReads)

            repository.archiveHabit(habit.id)
            assertEquals(emptyMap(), seen.last().totalsByHabit)
        }
}
