package dev.fyro.dailycommit.text

import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.date_full
import dev.fyro.dailycommit.resources.date_full_with_year
import dev.fyro.dailycommit.resources.date_month
import dev.fyro.dailycommit.resources.date_short
import dev.fyro.dailycommit.resources.date_short_with_year
import dev.fyro.dailycommit.resources.month_april
import dev.fyro.dailycommit.resources.month_april_short
import dev.fyro.dailycommit.resources.month_april_standalone
import dev.fyro.dailycommit.resources.month_august
import dev.fyro.dailycommit.resources.month_august_short
import dev.fyro.dailycommit.resources.month_august_standalone
import dev.fyro.dailycommit.resources.month_december
import dev.fyro.dailycommit.resources.month_december_short
import dev.fyro.dailycommit.resources.month_december_standalone
import dev.fyro.dailycommit.resources.month_february
import dev.fyro.dailycommit.resources.month_february_short
import dev.fyro.dailycommit.resources.month_february_standalone
import dev.fyro.dailycommit.resources.month_january
import dev.fyro.dailycommit.resources.month_january_short
import dev.fyro.dailycommit.resources.month_january_standalone
import dev.fyro.dailycommit.resources.month_july
import dev.fyro.dailycommit.resources.month_july_short
import dev.fyro.dailycommit.resources.month_july_standalone
import dev.fyro.dailycommit.resources.month_june
import dev.fyro.dailycommit.resources.month_june_short
import dev.fyro.dailycommit.resources.month_june_standalone
import dev.fyro.dailycommit.resources.month_march
import dev.fyro.dailycommit.resources.month_march_short
import dev.fyro.dailycommit.resources.month_march_standalone
import dev.fyro.dailycommit.resources.month_may
import dev.fyro.dailycommit.resources.month_may_short
import dev.fyro.dailycommit.resources.month_may_standalone
import dev.fyro.dailycommit.resources.month_november
import dev.fyro.dailycommit.resources.month_november_short
import dev.fyro.dailycommit.resources.month_november_standalone
import dev.fyro.dailycommit.resources.month_october
import dev.fyro.dailycommit.resources.month_october_short
import dev.fyro.dailycommit.resources.month_october_standalone
import dev.fyro.dailycommit.resources.month_september
import dev.fyro.dailycommit.resources.month_september_short
import dev.fyro.dailycommit.resources.month_september_standalone
import dev.fyro.dailycommit.resources.weekday_friday
import dev.fyro.dailycommit.resources.weekday_friday_short
import dev.fyro.dailycommit.resources.weekday_monday
import dev.fyro.dailycommit.resources.weekday_monday_short
import dev.fyro.dailycommit.resources.weekday_saturday
import dev.fyro.dailycommit.resources.weekday_saturday_short
import dev.fyro.dailycommit.resources.weekday_sunday
import dev.fyro.dailycommit.resources.weekday_sunday_short
import dev.fyro.dailycommit.resources.weekday_thursday
import dev.fyro.dailycommit.resources.weekday_thursday_short
import dev.fyro.dailycommit.resources.weekday_tuesday
import dev.fyro.dailycommit.resources.weekday_tuesday_short
import dev.fyro.dailycommit.resources.weekday_wednesday
import dev.fyro.dailycommit.resources.weekday_wednesday_short
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.StringResource

/** Adds the year when [date] is not in the year of [today]. */
internal fun formatFullDate(
    date: LocalDate,
    today: LocalDate = date,
): UiText {
    val weekday = uiText(date.dayOfWeek.label)
    val month = uiText(date.month.label)
    return if (date.year == today.year) {
        uiText(Res.string.date_full, weekday, month, date.day)
    } else {
        uiText(Res.string.date_full_with_year, weekday, month, date.day, date.year)
    }
}

/** Such as "Dec 24". */
internal fun formatShortDate(date: LocalDate): UiText =
    uiText(Res.string.date_short, uiText(date.month.shortLabel), date.day)

/** Such as "Dec 24, 2026". */
internal fun formatShortDateWithYear(date: LocalDate): UiText =
    uiText(Res.string.date_short_with_year, uiText(date.month.shortLabel), date.day, date.year)

/** Such as "December 2026". */
internal fun formatMonth(month: YearMonth): UiText =
    uiText(Res.string.date_month, uiText(month.month.standaloneLabel), month.year)

internal val DayOfWeek.label: StringResource
    get() =
        when (this) {
            DayOfWeek.MONDAY -> Res.string.weekday_monday
            DayOfWeek.TUESDAY -> Res.string.weekday_tuesday
            DayOfWeek.WEDNESDAY -> Res.string.weekday_wednesday
            DayOfWeek.THURSDAY -> Res.string.weekday_thursday
            DayOfWeek.FRIDAY -> Res.string.weekday_friday
            DayOfWeek.SATURDAY -> Res.string.weekday_saturday
            DayOfWeek.SUNDAY -> Res.string.weekday_sunday
        }

internal val DayOfWeek.shortLabel: StringResource
    get() =
        when (this) {
            DayOfWeek.MONDAY -> Res.string.weekday_monday_short
            DayOfWeek.TUESDAY -> Res.string.weekday_tuesday_short
            DayOfWeek.WEDNESDAY -> Res.string.weekday_wednesday_short
            DayOfWeek.THURSDAY -> Res.string.weekday_thursday_short
            DayOfWeek.FRIDAY -> Res.string.weekday_friday_short
            DayOfWeek.SATURDAY -> Res.string.weekday_saturday_short
            DayOfWeek.SUNDAY -> Res.string.weekday_sunday_short
        }

/** For a date with a day. Many languages use another form there than in [standaloneLabel]. */
internal val Month.label: StringResource
    get() =
        when (this) {
            Month.JANUARY -> Res.string.month_january
            Month.FEBRUARY -> Res.string.month_february
            Month.MARCH -> Res.string.month_march
            Month.APRIL -> Res.string.month_april
            Month.MAY -> Res.string.month_may
            Month.JUNE -> Res.string.month_june
            Month.JULY -> Res.string.month_july
            Month.AUGUST -> Res.string.month_august
            Month.SEPTEMBER -> Res.string.month_september
            Month.OCTOBER -> Res.string.month_october
            Month.NOVEMBER -> Res.string.month_november
            Month.DECEMBER -> Res.string.month_december
        }

internal val Month.standaloneLabel: StringResource
    get() =
        when (this) {
            Month.JANUARY -> Res.string.month_january_standalone
            Month.FEBRUARY -> Res.string.month_february_standalone
            Month.MARCH -> Res.string.month_march_standalone
            Month.APRIL -> Res.string.month_april_standalone
            Month.MAY -> Res.string.month_may_standalone
            Month.JUNE -> Res.string.month_june_standalone
            Month.JULY -> Res.string.month_july_standalone
            Month.AUGUST -> Res.string.month_august_standalone
            Month.SEPTEMBER -> Res.string.month_september_standalone
            Month.OCTOBER -> Res.string.month_october_standalone
            Month.NOVEMBER -> Res.string.month_november_standalone
            Month.DECEMBER -> Res.string.month_december_standalone
        }

internal val Month.shortLabel: StringResource
    get() =
        when (this) {
            Month.JANUARY -> Res.string.month_january_short
            Month.FEBRUARY -> Res.string.month_february_short
            Month.MARCH -> Res.string.month_march_short
            Month.APRIL -> Res.string.month_april_short
            Month.MAY -> Res.string.month_may_short
            Month.JUNE -> Res.string.month_june_short
            Month.JULY -> Res.string.month_july_short
            Month.AUGUST -> Res.string.month_august_short
            Month.SEPTEMBER -> Res.string.month_september_short
            Month.OCTOBER -> Res.string.month_october_short
            Month.NOVEMBER -> Res.string.month_november_short
            Month.DECEMBER -> Res.string.month_december_short
        }
