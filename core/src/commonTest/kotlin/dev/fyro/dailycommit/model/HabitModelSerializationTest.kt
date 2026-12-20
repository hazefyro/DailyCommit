package dev.fyro.dailycommit.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HabitModelSerializationTest {
    private val json = Json { encodeDefaults = true }

    @Test
    fun habitRoundTripSerialization() {
        val timestamp = Instant.parse("2026-12-20T00:00:00Z")
        val archivedAt = Instant.parse("2026-12-21T10:00:00Z")
        val habit =
            Habit(
                id = Uuid.parse("0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f"),
                name = "Read book",
                type = HabitType.MEASURABLE,
                targetValue = Fixed.of(50),
                unit = "pages",
                description = "Before sleep",
                icon = HabitIcon.BOOK_OPEN,
                color = HabitColor.VIOLET,
                sortOrder = 2,
                createdAt = timestamp,
                updatedAt = archivedAt,
                archivedAt = archivedAt,
            )

        val encoded = json.encodeToString(habit)
        val decoded = json.decodeFromString<Habit>(encoded)

        assertEquals(habit, decoded)
        assertTrue(encoded.contains("\"0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f\""))
        assertTrue(encoded.contains("\"MEASURABLE\""))
        assertTrue(encoded.contains("\"targetRaw\":5000"))
        assertTrue(encoded.contains("\"BOOK_OPEN\""))
        assertTrue(encoded.contains("\"VIOLET\""))
        assertTrue(encoded.contains("\"2026-12-21T10:00:00Z\""))
    }

    @Test
    fun habitCompletionRoundTripSerialization() {
        val timestamp = Instant.parse("2026-12-20T08:30:00Z")
        val completion =
            HabitCompletion(
                id = Uuid.parse("0193d0e5-1111-7222-8333-444455556666"),
                habitId = Uuid.parse("0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f"),
                value = Fixed.parse("35.5"),
                date = LocalDate(2026, 12, 20),
                note = "Chapter 3",
                createdAt = timestamp,
                updatedAt = timestamp,
            )

        val encoded = json.encodeToString(completion)
        val decoded = json.decodeFromString<HabitCompletion>(encoded)

        assertEquals(completion, decoded)
        assertTrue(encoded.contains("\"valueRaw\":3550"))
        assertTrue(encoded.contains("\"2026-12-20\""))
    }
}
