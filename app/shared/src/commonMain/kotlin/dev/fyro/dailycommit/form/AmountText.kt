package dev.fyro.dailycommit.form

import dev.fyro.dailycommit.model.Fixed

internal const val AMOUNT_ERROR = "Enter 0 or more, with up to 2 decimals"

/** Null when a typed amount is not a number or is negative. */
internal fun parseAmount(text: String): Fixed? = Fixed.parseOrNull(text)?.takeIf { it >= Fixed.ZERO }

internal fun increaseAmount(text: String): String {
    val current = parseAmount(text) ?: Fixed.ZERO
    if (current > Fixed(Long.MAX_VALUE) - Fixed.ONE) return text
    return (current + Fixed.ONE).toString()
}

internal fun decreaseAmount(text: String): String {
    val current = parseAmount(text) ?: return text
    return maxOf(Fixed.ZERO, current - Fixed.ONE).toString()
}

internal fun canDecreaseAmount(text: String): Boolean = parseAmount(text)?.let { it > Fixed.ZERO } ?: false
