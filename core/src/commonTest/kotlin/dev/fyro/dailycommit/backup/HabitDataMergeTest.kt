package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.domain.recordCompletion
import dev.fyro.dailycommit.domain.replaceDay
import dev.fyro.dailycommit.domain.toggleBooleanCompletion
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class HabitDataMergeTest {
    private val today = LocalDate(2026, 12, 24)
    private val t1 = Instant.parse("2026-12-24T08:00:00Z")
    private val t2 = Instant.parse("2026-12-24T09:00:00Z")
    private val t3 = Instant.parse("2026-12-24T10:00:00Z")
    private val water = Habit(name = "Water", type = HabitType.COUNT, targetValue = Fixed.of(8), createdAt = t1)
    private val read = Habit(name = "Read", createdAt = t1)
    private val synced = emptyList<HabitCompletion>().recordCompletion(water, today, value = Fixed.of(3), at = t1)

    /** Merges both ways, checks that the order does not matter, and returns the entries that count. */
    private fun mergedEntries(
        phone: List<HabitCompletion>,
        computer: List<HabitCompletion>,
    ): List<HabitCompletion> =
        merge(HabitData(completions = phone), HabitData(completions = computer))
            .completions
            .filter { it.deletedAt == null }

    private fun merge(
        phone: HabitData,
        computer: HabitData,
    ): HabitData {
        val onPhone = phone.applying(phone.changesFrom(computer))
        val onComputer = computer.applying(computer.changesFrom(phone))
        assertEquals(onPhone.habits.toSet(), onComputer.habits.toSet())
        assertEquals(onPhone.completions.toSet(), onComputer.completions.toSet())
        assertEquals(HabitData(), onPhone.changesFrom(onComputer))
        return onPhone
    }

    @Test
    fun laterCorrectionCountsOnce() {
        val entry =
            mergedEntries(
                phone = synced.replaceDay(water, today, total = Fixed.of(8), at = t2),
                computer = synced.replaceDay(water, today, total = Fixed.of(6), note = "Later", at = t3),
            ).single()

        assertEquals(Fixed.of(6), entry.value)
        assertEquals("Later", entry.note)
    }

    @Test
    fun laterClearedDayWinsOverACorrection() {
        val corrected = synced.replaceDay(water, today, total = Fixed.of(8), at = t2)
        val cleared = synced.replaceDay(water, today, total = Fixed.ZERO, at = t3)

        assertEquals(emptyList(), mergedEntries(corrected, cleared))
    }

    @Test
    fun laterToggleCountsOnce() {
        val done = emptyList<HabitCompletion>().toggle(t1)
        val undone = done.toggle(t2)

        assertEquals(t2, mergedEntries(done, emptyList<HabitCompletion>().toggle(t2)).single().updatedAt)
        assertEquals(emptyList(), mergedEntries(done, undone))
        assertEquals(t3, mergedEntries(undone, undone.toggle(t3)).single().updatedAt)
    }

    @Test
    fun entriesAddedOnBothSidesAddUp() {
        val entries =
            mergedEntries(
                phone = synced.recordCompletion(water, today, at = t2),
                computer = synced.recordCompletion(water, today, at = t2),
            )

        assertEquals(listOf(Fixed.of(3), Fixed.ONE, Fixed.ONE), entries.map { it.value })
    }

    @Test
    fun differentVersionsWithTheSameUpdateTimeGiveOneResult() {
        merge(
            HabitData(listOf(water.edit(name = "Tea", at = t2))),
            HabitData(listOf(water.edit(name = "Mate", at = t2))),
        )

        val entries =
            mergedEntries(
                phone = synced.replaceDay(water, today, total = Fixed.of(8), at = t2),
                computer = synced.replaceDay(water, today, total = Fixed.of(6), at = t2),
            )
        assertEquals(1, entries.size)
    }

    @Test
    fun deletedHabitWinsOverALaterEdit() {
        val deleted = water.delete(t2)

        assertEquals(
            listOf(deleted),
            merge(HabitData(listOf(water.edit(name = "Tea", at = t3))), HabitData(listOf(deleted))).habits,
        )
    }

    private fun List<HabitCompletion>.toggle(at: Instant) = toggleBooleanCompletion(read, today, at = at)
}
