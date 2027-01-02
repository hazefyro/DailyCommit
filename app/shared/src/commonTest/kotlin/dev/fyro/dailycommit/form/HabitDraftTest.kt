package dev.fyro.dailycommit.form

import androidx.compose.runtime.saveable.SaverScope
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitFrequency
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitType
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class HabitDraftTest {
    private val filled =
        HabitDraft(
            name = "Run",
            description = "Before work",
            type = HabitType.MEASURABLE,
            targetText = "2,5",
            unit = "km",
            frequencyChoice = FrequencyChoice.WEEKLY,
            weeklyTimes = 4,
            icon = HabitIcon.ACTIVITY,
            color = HabitColor.TANGERINE,
            hasReminder = true,
            reminderTime = LocalTime(7, 30),
        )

    @Test
    fun everyTypeCanHaveEveryFrequency() {
        for (type in HabitType.entries) {
            for (choice in FrequencyChoice.entries) {
                val habit =
                    HabitDraft(name = "Habit", frequencyChoice = choice, weeklyTimes = 7).withType(type).toHabit()
                val expected =
                    when (choice) {
                        FrequencyChoice.DAILY -> HabitFrequency.Daily
                        FrequencyChoice.WEEKLY -> HabitFrequency.Weekly(7)
                        FrequencyChoice.NONE -> HabitFrequency.None
                    }
                assertEquals(type, habit.type)
                assertEquals(expected, habit.frequency)
            }
        }
    }

    @Test
    fun trimsTextAndDropsBlankOptionalValues() {
        val habit = filled.copy(name = "  Run ", description = "  ", unit = " ").toHabit()

        assertEquals("Run", habit.name)
        assertNull(habit.description)
        assertNull(habit.unit)
        assertEquals(Fixed(250), habit.targetValue)
    }

    @Test
    fun checkHabitIgnoresTargetAndUnit() {
        val draft = filled.copy(type = HabitType.BOOLEAN, targetText = "abc")

        assertTrue(draft.isValid)
        assertEquals(Fixed.ONE, draft.toHabit().targetValue)
        assertNull(draft.toHabit().unit)
    }

    @Test
    fun rejectsBlankNameAndInvalidTarget() {
        assertFalse(filled.copy(name = " ").isNameValid)
        for (target in listOf("", "abc", "-1", "1.234")) {
            assertFalse(filled.copy(targetText = target).isTargetValid, "Target '$target'")
        }
        assertTrue(filled.copy(targetText = "0").isValid)
        assertFailsWith<IllegalArgumentException> { filled.copy(name = "").toHabit() }
    }

    @Test
    fun changingTypeSetsItsDefaultTarget() {
        val count = HabitDraft().withType(HabitType.COUNT)
        assertEquals("5", count.targetText)
        assertEquals("8", count.copy(targetText = "8").withType(HabitType.COUNT).targetText)
        assertEquals("30", count.withType(HabitType.MEASURABLE).targetText)
    }

    @Test
    fun targetStepsKeepDecimalsAndStayInRange() {
        assertEquals("3.5", filled.increaseTarget().targetText)
        assertEquals("1.5", filled.decreaseTarget().targetText)
        assertEquals("0", filled.copy(targetText = "0.5").decreaseTarget().targetText)
        assertFalse(filled.copy(targetText = "0").canDecreaseTarget)
        assertEquals("1", filled.copy(targetText = "").increaseTarget().targetText)

        val largest = filled.copy(targetText = Fixed(Long.MAX_VALUE).toString())
        assertEquals(largest, largest.increaseTarget())
    }

    @Test
    fun draftOfHabitKeepsItsValues() {
        for (frequency in listOf(HabitFrequency.Daily, HabitFrequency.Weekly(2), HabitFrequency.None)) {
            val habit =
                Habit(
                    name = "Run",
                    type = HabitType.MEASURABLE,
                    targetValue = Fixed(250),
                    unit = "km",
                    frequency = frequency,
                    description = "Before work",
                    icon = HabitIcon.ACTIVITY,
                    color = HabitColor.TANGERINE,
                    reminderTime = LocalTime(7, 30),
                )
            val copy = HabitDraft.of(habit).toHabit()

            assertEquals(habit, copy.copy(id = habit.id, createdAt = habit.createdAt, updatedAt = habit.updatedAt))
        }
    }

    @Test
    fun reminderIsOffUntilItIsTurnedOn() {
        val draft = HabitDraft(name = "Read")

        assertNull(draft.toHabit().reminderTime)
        assertEquals(LocalTime(20, 0), draft.copy(hasReminder = true).toHabit().reminderTime)
        assertFalse(HabitDraft.of(draft.toHabit()).hasReminder)
    }

    @Test
    fun turningTheReminderOffRemovesItsTime() {
        val habit = filled.toHabit()
        val turnedOff = HabitDraft.of(habit).copy(hasReminder = false)

        assertNull(turnedOff.applyTo(habit, at = habit.updatedAt).reminderTime)
        assertEquals(LocalTime(7, 30), turnedOff.copy(hasReminder = true).toHabit().reminderTime)
    }

    @Test
    fun appliedDraftKeepsIdentity() {
        val habit =
            Habit(
                name = "Walk",
                sortOrder = 3,
                createdAt = Instant.parse("2026-12-01T12:00:00Z"),
            )
        val editedAt = Instant.parse("2026-12-21T12:00:00Z")

        val edited = filled.applyTo(habit, at = editedAt)

        val expected = filled.toHabit()
        assertEquals(
            expected.copy(id = habit.id, sortOrder = 3, createdAt = habit.createdAt, updatedAt = editedAt),
            edited,
        )
        assertFailsWith<IllegalArgumentException> { filled.copy(name = " ").applyTo(habit, at = editedAt) }
    }

    @Test
    fun becomingACheckHabitDropsTargetAndUnit() {
        val habit = filled.toHabit()

        val edited = HabitDraft.of(habit).copy(type = HabitType.BOOLEAN).applyTo(habit, at = habit.updatedAt)

        assertEquals(HabitType.BOOLEAN, edited.type)
        assertEquals(Fixed.ONE, edited.targetValue)
        assertNull(edited.unit)
    }

    @Test
    fun onlyATypeWithAnotherGoalChangesHistory() {
        val check = HabitDraft(name = "Run")
        val count = check.copy(type = HabitType.COUNT, targetText = "8")
        val measure = count.copy(type = HabitType.MEASURABLE)

        assertFalse(count.copy(targetText = "9").changesHistoryOf(count))

        assertFalse(check.copy(type = HabitType.COUNT).changesHistoryOf(check))
        assertFalse(count.copy(targetText = "0").changesHistoryOf(check))
        assertTrue(count.changesHistoryOf(check))

        assertTrue(count.copy(type = HabitType.BOOLEAN).changesHistoryOf(count))
        assertFalse(check.changesHistoryOf(count.copy(targetText = "0")))

        assertFalse(measure.changesHistoryOf(count))
        assertTrue(measure.copy(targetText = "9").changesHistoryOf(count))
        assertFalse(measure.copy(targetText = "").changesHistoryOf(count))
    }

    @Test
    fun savedDraftIsRestored() {
        val saved = with(HabitDraft.Saver) { SaverScope { true }.save(filled) }

        assertEquals(filled, HabitDraft.Saver.restore(assertNotNull(saved)))
    }
}
