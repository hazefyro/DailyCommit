package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class HabitModelValidationTest {
    @Test
    fun habitAllowsDefaultNullableFields() {
        val habit =
            Habit(
                name = "Meditate",
                colorHex = "#2EA043",
            )

        assertEquals(HabitType.BOOLEAN, habit.type)
        assertEquals(1.0, habit.targetValue)
        assertEquals(null, habit.unit)
        assertEquals(null, habit.description)
        assertEquals(habit.createdAt, habit.updatedAt)
    }

    @Test
    fun habitRejectsBlankName() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "   ", colorHex = "#2EA043")
        }
    }

    @Test
    fun habitRejectsNegativeTargetValue() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", targetValue = -1.0, colorHex = "#2EA043")
        }
    }

    @Test
    fun habitRejectsNonFiniteTargetValue() {
        listOf(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN).forEach { invalidTarget ->
            assertFailsWith<IllegalArgumentException> {
                Habit(name = "Read", targetValue = invalidTarget, colorHex = "#2EA043")
            }
        }
    }

    @Test
    fun habitRejectsBlankUnitAndDescription() {
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", unit = "  ", colorHex = "#2EA043")
        }
        assertFailsWith<IllegalArgumentException> {
            Habit(name = "Read", description = "", colorHex = "#2EA043")
        }
    }

    @Test
    fun habitRejectsInvalidColorHex() {
        val invalidColors = listOf("", "2EA043", "#FFF", "#12345678", "#GGGGGG", "green")
        invalidColors.forEach { color ->
            assertFailsWith<IllegalArgumentException> {
                Habit(name = "Meditate", colorHex = color)
            }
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

        assertEquals(1.0, completion.value)
        assertEquals(null, completion.note)
        assertEquals(null, completion.deletedAt)
        assertEquals(completion.createdAt, completion.updatedAt)
    }

    @Test
    fun habitCompletionRejectsNonPositiveValue() {
        val habitId = Uuid.generateV7()
        val date = LocalDate(2026, 12, 20)

        assertFailsWith<IllegalArgumentException> {
            HabitCompletion(habitId = habitId, value = 0.0, date = date)
        }
        assertFailsWith<IllegalArgumentException> {
            HabitCompletion(habitId = habitId, value = -5.0, date = date)
        }
    }

    @Test
    fun habitCompletionRejectsNonFiniteValue() {
        val habitId = Uuid.generateV7()
        val date = LocalDate(2026, 12, 20)

        listOf(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN).forEach { invalidValue ->
            assertFailsWith<IllegalArgumentException> {
                HabitCompletion(habitId = habitId, value = invalidValue, date = date)
            }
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
