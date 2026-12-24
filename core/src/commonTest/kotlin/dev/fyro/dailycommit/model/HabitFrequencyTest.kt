package dev.fyro.dailycommit.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant

class HabitFrequencyTest {
    private val json = Json { encodeDefaults = true }

    @Test
    fun habitIsDailyByDefault() {
        assertEquals(HabitFrequency.Daily, Habit(name = "Read").frequency)
    }

    @Test
    fun weeklyAcceptsOneToSevenTimes() {
        assertEquals(1, HabitFrequency.Weekly(1).times)
        assertEquals(7, HabitFrequency.Weekly(7).times)
        assertFailsWith<IllegalArgumentException> { HabitFrequency.Weekly(0) }
        assertFailsWith<IllegalArgumentException> { HabitFrequency.Weekly(8) }
    }

    @Test
    fun habitRoundTripKeepsEveryFrequency() {
        for (frequency in listOf(HabitFrequency.Daily, HabitFrequency.Weekly(3), HabitFrequency.None)) {
            val habit = Habit(name = "Gym", frequency = frequency)

            assertEquals(habit, json.decodeFromString<Habit>(json.encodeToString(habit)))
        }
    }

    @Test
    fun frequencyUsesStableSerializedNames() {
        assertTrue(encodedWith(HabitFrequency.Daily).contains(""""frequency":{"type":"daily"}"""))
        assertTrue(encodedWith(HabitFrequency.Weekly(3)).contains(""""frequency":{"type":"weekly","times":3}"""))
        assertTrue(encodedWith(HabitFrequency.None).contains(""""frequency":{"type":"none"}"""))
    }

    @Test
    fun jsonWithoutFrequencyReadsAsDaily() {
        val saved =
            """
            {"id":"0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f","name":"Read book","type":"MEASURABLE","targetRaw":5000,
            "unit":"pages","createdAt":"2026-12-20T00:00:00Z","updatedAt":"2026-12-20T00:00:00Z"}
            """.trimIndent()

        val habit = json.decodeFromString<Habit>(saved)

        assertEquals(HabitFrequency.Daily, habit.frequency)
        assertEquals("Read book", habit.name)
    }

    @Test
    fun jsonWithInvalidWeeklyTimesIsRejected() {
        val saved = encodedWith(HabitFrequency.Weekly(3)).replace("\"times\":3", "\"times\":8")

        assertFailsWith<IllegalArgumentException> { json.decodeFromString<Habit>(saved) }
    }

    @Test
    fun editChangesFrequencyOnlyWhenAsked() {
        val createdAt = Instant.parse("2026-12-21T09:00:00Z")
        val editedAt = Instant.parse("2026-12-21T10:00:00Z")
        val habit = Habit(name = "Gym", frequency = HabitFrequency.Weekly(3), createdAt = createdAt)

        assertEquals(HabitFrequency.Weekly(3), habit.edit(name = "Workout", at = editedAt).frequency)

        val edited = habit.edit(frequency = HabitFrequency.None, at = editedAt)
        assertEquals(HabitFrequency.None, edited.frequency)
        assertEquals(editedAt, edited.updatedAt)
    }

    private fun encodedWith(frequency: HabitFrequency): String =
        json.encodeToString(Habit(name = "Gym", frequency = frequency))
}
