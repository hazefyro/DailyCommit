package dev.fyro.dailycommit.today

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Kept together, because a new time zone changes the calendar even when the date stays the same. */
internal data class LocalDay(
    val date: LocalDate,
    val timeZone: TimeZone,
)
