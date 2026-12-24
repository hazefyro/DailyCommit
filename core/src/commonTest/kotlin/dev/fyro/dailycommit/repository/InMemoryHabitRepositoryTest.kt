package dev.fyro.dailycommit.repository

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class InMemoryHabitRepositoryTest : HabitRepositoryContract() {
    private val today = LocalDate(2026, 12, 21)
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00Z")

    override fun createEmptyRepository(): HabitRepository = InMemoryHabitRepository()

    @Test
    fun rejectsDuplicateInitialHabitIds() {
        val habit = Habit(name = "Meditate", createdAt = t1)
        assertFailsWith<IllegalArgumentException> {
            InMemoryHabitRepository(initialHabits = listOf(habit, habit.copy(name = "Duplicate")))
        }
    }

    @Test
    fun copiesInitialListsDefensively() =
        runTest {
            val habit = Habit(name = "Meditate", createdAt = t1)
            val completion = HabitCompletion(habitId = habit.id, value = Fixed.ONE, date = today, createdAt = t1)
            val externalHabits = mutableListOf(habit)
            val externalCompletions = mutableListOf(completion)

            val repo =
                InMemoryHabitRepository(
                    initialHabits = externalHabits,
                    initialCompletions = externalCompletions,
                )

            externalHabits.add(habit.copy(name = "Mutated duplicate"))
            externalHabits.add(Habit(name = "Injected", createdAt = t2))
            externalCompletions.clear()

            assertEquals(listOf(habit), repo.observeHabits().first())
            assertEquals(listOf(completion), repo.getCompletions(habit.id, today))
        }
}
