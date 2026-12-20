package dev.fyro.dailycommit.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FixedTest {
    @Test
    fun parsesValidIntegersAndDecimals() {
        assertEquals(Fixed(0L), Fixed.parse("0"))
        assertEquals(Fixed(0L), Fixed.parse("-0.00"))
        assertEquals(Fixed(100L), Fixed.parse("1"))
        assertEquals(Fixed(150L), Fixed.parse("1.5"))
        assertEquals(Fixed(150L), Fixed.parse("  1,50  "))
        assertEquals(Fixed(50L), Fixed.parse(".5"))
        assertEquals(Fixed(5L), Fixed.parse("0.05"))
        assertEquals(Fixed(-25L), Fixed.parse("-0.25"))
        assertEquals(Fixed(250L), Fixed.parse("+2.5"))
        assertEquals(Fixed(Long.MAX_VALUE), Fixed.parse("92233720368547758.07"))
        assertEquals(Fixed(Long.MIN_VALUE), Fixed.parse("-92233720368547758.08"))
    }

    @Test
    fun rejectsMalformedTooPreciseOrOverflowingStrings() {
        val invalid =
            listOf(
                "",
                "   ",
                ".",
                "-.",
                "+",
                "-",
                "1.555",
                "0.001",
                "1.2.3",
                "abc",
                "1e2",
                "Infinity",
                "NaN",
                "92233720368547758.08",
                "-92233720368547758.09",
            )
        invalid.forEach { input ->
            assertNull(Fixed.parseOrNull(input), "Expected null for '$input'")
            assertFailsWith<IllegalArgumentException> { Fixed.parse(input) }
        }
    }

    @Test
    fun exactDecimalArithmeticWithoutFloatingPointDrift() {
        val a = Fixed.parse("0.1")
        val b = Fixed.parse("0.7")
        val expected = Fixed.parse("0.8")

        assertEquals(expected, a + b)
        assertEquals(Fixed.parse("0.6"), b - a)
        assertEquals(Fixed.parse("-0.1"), -a)
        assertEquals(expected, listOf(a, b).sumOfFixed { it })
        assertTrue(a < b)
        assertTrue(Fixed.ZERO.isZero)
        assertTrue(a.isPositive)
        assertTrue((-a).isNegative)
        assertFalse(a.isNegative)
    }

    @Test
    fun detectsArithmeticOverflow() {
        assertFailsWith<ArithmeticException> { Fixed(Long.MAX_VALUE) + Fixed(1L) }
        assertFailsWith<ArithmeticException> { Fixed(Long.MIN_VALUE) - Fixed(1L) }
        assertFailsWith<ArithmeticException> { -Fixed(Long.MIN_VALUE) }
        assertFailsWith<ArithmeticException> { Fixed.of(Long.MAX_VALUE) }
    }

    @Test
    fun convertsFromWholeAndDoubleSafely() {
        assertEquals(Fixed(500L), Fixed.of(5))
        assertEquals(Fixed(150L), Fixed.of(1.5))
        assertEquals(Fixed(155L), Fixed.of(1.554))
        assertEquals(Fixed(156L), Fixed.of(1.556))
        assertEquals(1.5, Fixed(150L).toDouble())

        assertFailsWith<IllegalArgumentException> { Fixed.of(Double.NaN) }
        assertFailsWith<IllegalArgumentException> { Fixed.of(Double.POSITIVE_INFINITY) }
        assertFailsWith<IllegalArgumentException> { Fixed.of(1e20) }
    }

    @Test
    fun formatsCleanDisplayStrings() {
        assertEquals("0", Fixed.ZERO.toString())
        assertEquals("1", Fixed.ONE.toString())
        assertEquals("1.5", Fixed(150L).toString())
        assertEquals("1.05", Fixed(105L).toString())
        assertEquals("-0.25", Fixed(-25L).toString())
        assertEquals("-0.08", Fixed(-8L).toString())
        assertEquals("92233720368547758.07", Fixed(Long.MAX_VALUE).toString())
        assertEquals("-92233720368547758.08", Fixed(Long.MIN_VALUE).toString())
    }

    @Test
    fun serializesAsRawLongInJson() {
        val encoded = Json.encodeToString(Fixed.parse("1.5"))
        assertEquals("150", encoded)
        assertEquals(Fixed(150L), Json.decodeFromString<Fixed>(encoded))
    }
}
