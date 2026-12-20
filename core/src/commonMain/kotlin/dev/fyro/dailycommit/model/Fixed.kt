package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Fixed-point decimal backed by a scaled [Long] with 2 decimal places ([SCALE] = 100).
 * Example: 1.5 is stored as raw = 150.
 * Do not change [SCALE] without a persistence migration.
 */
@Serializable
@JvmInline
value class Fixed(
    val raw: Long,
) : Comparable<Fixed> {
    val isZero: Boolean
        get() = raw == 0L

    val isPositive: Boolean
        get() = raw > 0L

    val isNegative: Boolean
        get() = raw < 0L

    operator fun plus(other: Fixed): Fixed {
        val result = raw + other.raw
        if (((raw xor result) and (other.raw xor result)) < 0L) {
            throw ArithmeticException("Fixed addition overflow: $this + $other")
        }
        return Fixed(result)
    }

    operator fun minus(other: Fixed): Fixed {
        val result = raw - other.raw
        if (((raw xor other.raw) and (raw xor result)) < 0L) {
            throw ArithmeticException("Fixed subtraction overflow: $this - $other")
        }
        return Fixed(result)
    }

    operator fun unaryMinus(): Fixed {
        if (raw == Long.MIN_VALUE) {
            throw ArithmeticException("Fixed negation overflow")
        }
        return Fixed(-raw)
    }

    override operator fun compareTo(other: Fixed): Int = raw.compareTo(other.raw)

    /**
     * Converts to [Double] for visual UI ratios only (such as progress bars or heatmap intensity).
     */
    fun toDouble(): Double = raw.toDouble() / SCALE

    override fun toString(): String {
        val sign = if (raw < 0L) "-" else ""
        val whole = abs(raw / SCALE)
        val frac = abs(raw % SCALE)
        return when {
            frac == 0L -> "$sign$whole"
            frac % 10L == 0L -> "$sign$whole.${frac / 10L}"
            else -> "$sign$whole.${frac.toString().padStart(DECIMAL_PLACES, '0')}"
        }
    }

    companion object {
        const val SCALE: Long = 100L
        const val DECIMAL_PLACES: Int = 2

        private const val MIN_WHOLE: Long = Long.MIN_VALUE / SCALE
        private const val MAX_WHOLE: Long = Long.MAX_VALUE / SCALE
        private const val MAX_SAFE_DOUBLE: Double = 9.0e15

        val ZERO: Fixed = Fixed(0L)
        val ONE: Fixed = Fixed(SCALE)

        fun of(whole: Int): Fixed = of(whole.toLong())

        fun of(whole: Long): Fixed {
            if (whole !in MIN_WHOLE..MAX_WHOLE) {
                throw ArithmeticException("Fixed overflow for whole value: $whole")
            }
            return Fixed(whole * SCALE)
        }

        fun of(value: Double): Fixed {
            require(value.isFinite()) { "Fixed value must be finite: $value" }
            require(abs(value) <= MAX_SAFE_DOUBLE) { "Fixed value out of range: $value" }
            return Fixed((value * SCALE).roundToLong())
        }

        fun parse(input: String): Fixed = requireNotNull(parseOrNull(input)) { "Invalid Fixed value: '$input'" }

        fun parseOrNull(input: String): Fixed? {
            val normalized = input.trim().replace(',', '.')
            if (normalized.isEmpty()) return null

            val negative = normalized.startsWith('-')
            val unsigned =
                if (negative || normalized.startsWith('+')) {
                    normalized.substring(1)
                } else {
                    normalized
                }

            return parseUnsignedOrNull(unsigned, negative)
        }

        private fun parseUnsignedOrNull(
            unsigned: String,
            negative: Boolean,
        ): Fixed? {
            val dotIndex = unsigned.indexOf('.')
            val wholePart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
            val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex + 1) else ""

            val validSyntax =
                (wholePart.isNotEmpty() || fracPart.isNotEmpty()) &&
                    fracPart.length <= DECIMAL_PLACES &&
                    wholePart.all { it in '0'..'9' } &&
                    fracPart.all { it in '0'..'9' }

            return if (validSyntax) {
                accumulateRawOrNull(wholePart, fracPart.padEnd(DECIMAL_PLACES, '0'), negative)?.let(::Fixed)
            } else {
                null
            }
        }

        private fun accumulateRawOrNull(
            wholePart: String,
            paddedFrac: String,
            negative: Boolean,
        ): Long? {
            val limit = if (negative) Long.MIN_VALUE else -Long.MAX_VALUE
            val multLimit = limit / 10L
            var acc = 0L

            for (ch in wholePart + paddedFrac) {
                val digit = ch - '0'
                if (acc < multLimit || acc * 10L < limit + digit) return null
                acc = acc * 10L - digit
            }
            return if (negative) acc else -acc
        }
    }
}

inline fun <T> Iterable<T>.sumOfFixed(selector: (T) -> Fixed): Fixed {
    var sum = Fixed.ZERO
    for (element in this) {
        sum += selector(element)
    }
    return sum
}
