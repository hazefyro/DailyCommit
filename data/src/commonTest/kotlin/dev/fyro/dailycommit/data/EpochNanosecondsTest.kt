package dev.fyro.dailycommit.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class EpochNanosecondsTest {
    @Test
    fun keepsFullPrecisionBeforeAndAfterEpoch() {
        val texts =
            listOf(
                "1677-09-21T00:12:44Z",
                "1969-12-31T23:59:59.999999999Z",
                "1970-01-01T00:00:00Z",
                "2026-12-21T08:00:00.123456789Z",
                "2262-04-11T23:47:15.999999999Z",
            )
        val instants = texts.map(Instant::parse)
        val stored = instants.map(Instant::toEpochNanoseconds)

        assertEquals(instants, stored.map(::instantOfEpochNanoseconds))
        assertEquals(stored.sorted(), stored)
    }

    @Test
    fun rejectsTimestampsThatDoNotFit() {
        assertFailsWith<IllegalArgumentException> { Instant.DISTANT_FUTURE.toEpochNanoseconds() }
        assertFailsWith<IllegalArgumentException> { Instant.DISTANT_PAST.toEpochNanoseconds() }
    }
}
