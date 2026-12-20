package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class HabitModelValidationTest {
    @Test
    fun habitAllowsDefaultNullableFields() {
        val habit = Habit(name = "Meditate")

        assertEquals(HabitType.BOOLEAN, habit.type)
        assertEquals(Fixed.ONE, habit.targetValue)
        assertEquals(null, habit.unit)
        assertEquals(null, habit.description)
        assertEquals(HabitIcon.TERMINAL, habit.icon)
        assertEquals(HabitColor.EMERALD, habit.color)
        assertEquals(0, habit.sortOrder)
        assertEquals(null, habit.archivedAt)
        assertEquals(null, habit.deletedAt)
        assertEquals(habit.createdAt, habit.updatedAt)
    }

    @Test
    fun habitRejectsBlankName() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "   ")
        }
    }

    @Test
    fun habitRejectsNegativeTargetValue() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", targetValue = Fixed.of(-1))
        }
    }

    @Test
    fun habitRejectsNegativeSortOrder() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", sortOrder = -1)
        }
    }

    @Test
    fun habitRejectsBlankUnitAndDescription() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", unit = "  ")
        }
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", description = "")
        }
    }

    @Test
    fun habitCompletionAllowsDefaultFields() {
        val habitId = Uuid.generateV7()
        val date = LocalDate(2026, 12, 20)
        val completion =
            HabitCompletion(
                habitId = habitId,
                date = date,
            )

        assertEquals(Fixed.ONE, completion.value)
        assertEquals(null, completion.note)
        assertEquals(null, completion.deletedAt)
        assertEquals(completion.createdAt, completion.updatedAt)
    }

    @Test
    fun habitCompletionRejectsNonPositiveValue() {
        val habitId = Uuid.generateV7()
        val date = LocalDate(2026, 12, 20)

        assertFailsWith<IllegalArgumentException> {
            HabitCompletion(habitId = habitId, value = Fixed.ZERO, date = date)
        }
        assertFailsWith<IllegalArgumentException> {
            HabitCompletion(habitId = habitId, value = Fixed.of(-5), date = date)
        }
    }

    @Test
    fun habitCompletionRejectsBlankNote() {
        val habitId = Uuid.generateV7()
        val date = LocalDate(2026, 12, 20)

        assertFailsWith<IllegalArgumentException> {
            HabitCompletion(habitId = habitId, date = date, note = "   ")
        }
    }
}
