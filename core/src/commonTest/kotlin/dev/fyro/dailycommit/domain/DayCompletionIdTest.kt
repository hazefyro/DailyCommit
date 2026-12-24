package dev.fyro.dailycommit.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DayCompletionIdTest {
    private val habitId = Uuid.parse("019b3f5a-1c80-7a3e-9b12-4d5e6f708192")

    /** Never change these values: existing data is stored under them. */
    @Test
    fun matchesTheFixedValues() {
        val expected =
            mapOf(
                LocalDate(2026, 12, 24) to "019b3f5a-4dcb-8a3e-9b12-4d5e6f708192",
                LocalDate(2026, 12, 25) to "019b3f5a-4dcc-8a3e-9b12-4d5e6f708192",
                LocalDate(1970, 1, 1) to "019b3f5a-1c80-8a3e-9b12-4d5e6f708192",
                LocalDate(1969, 12, 31) to "fe64c0a5-e37f-8a3e-9b12-4d5e6f708192",
            )

        assertEquals(expected, expected.mapValues { (date, _) -> dayCompletionId(habitId, date).toString() })
    }
}
