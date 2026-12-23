package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ImportSummaryTest {
    private val t1 = Instant.parse("2026-12-21T08:00:00Z")
    private val t2 = Instant.parse("2026-12-21T09:00:00Z")
    private val read = Habit(name = "Read", createdAt = t1)
    private val water = Habit(name = "Water", createdAt = t1)
    private val entry = HabitCompletion(habitId = read.id, date = LocalDate(2026, 12, 21), createdAt = t1)
    private val current = HabitData(listOf(read), listOf(entry))

    private fun summaryOfImport(incoming: HabitData) = current.summaryOf(current.changesFrom(incoming))

    @Test
    fun countsAddedAndChangedRecords() {
        val incoming =
            HabitData(
                habits = listOf(read.delete(t2), water),
                completions = listOf(entry.copy(note = "Late", updatedAt = t2)) + List(3) { newEntry() },
            )

        assertEquals(
            ImportSummary(addedHabits = 1, changedHabits = 1, addedEntries = 3, changedEntries = 1),
            summaryOfImport(incoming),
        )
    }

    @Test
    fun ignoresSameAndOlderRecords() {
        assertTrue(summaryOfImport(current).isEmpty)
        assertTrue(
            HabitData(listOf(read.archive(t2)))
                .let { newer -> newer.summaryOf(newer.changesFrom(current.copy(completions = emptyList()))) }
                .isEmpty,
        )
    }

    @Test
    fun leavesOutNewRecordsOfDeletedHabits() {
        val incoming = HabitData(listOf(water.delete(t2)), listOf(newEntry(), newEntry().copy(deletedAt = t2)))

        assertEquals(incoming, current.changesFrom(incoming))
        assertTrue(summaryOfImport(incoming).isEmpty)

        val deletedHere = HabitData(listOf(water.delete(t2)))
        val older = HabitData(listOf(water), listOf(newEntry()))
        assertTrue(deletedHere.summaryOf(deletedHere.changesFrom(older)).isEmpty)
    }

    @Test
    fun rejectsEntriesThatMakeADayTotalTooLarge() {
        val largest = HabitData(completions = listOf(entry.copy(id = Uuid.generateV7(), value = Fixed(Long.MAX_VALUE))))

        assertFailsWith<ArithmeticException> { current.changesFrom(largest) }
        assertEquals(largest, HabitData().changesFrom(largest))
    }

    private fun newEntry() = HabitCompletion(habitId = water.id, date = LocalDate(2026, 12, 20), createdAt = t1)
}
