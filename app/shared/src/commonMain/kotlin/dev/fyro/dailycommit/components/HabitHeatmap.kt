package dev.fyro.dailycommit.components

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.isWeeklyGoalMet
import dev.fyro.dailycommit.domain.progressOf
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.grid_days
import dev.fyro.dailycommit.resources.grid_description
import dev.fyro.dailycommit.resources.grid_description_with_goal
import dev.fyro.dailycommit.resources.grid_goals
import dev.fyro.dailycommit.resources.grid_weeks
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.text.uiTextFor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal const val DAYS_IN_WEEK = 7

internal enum class HeatmapMark {
    ENTRY,
    EMPTY,
    FUTURE,
}

@Immutable
internal data class HeatmapDay(
    val date: LocalDate,
    val progress: Double,
    val mark: HeatmapMark,
)

@Immutable
internal data class HeatmapWeek(
    val monday: LocalDate,
    val isGoalMet: Boolean,
    val days: List<HeatmapDay>,
)

@Immutable
internal data class HabitHeatmap(
    val today: LocalDate,
    val weeks: List<HeatmapWeek>,
    /** Today completes 7, 14, 21 and so on days in a row. */
    val isFullStreakWeek: Boolean = false,
)

/** The last [weekCount] weeks, Monday to Sunday, ending with the week of [today]. */
internal fun Habit.heatmap(
    totals: DailyTotals,
    today: LocalDate,
    weekCount: Int,
    isFullStreakWeek: Boolean = false,
): HabitHeatmap {
    val currentMonday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

    val weeks =
        List(weekCount) { index ->
            val monday = currentMonday.minus(weekCount - 1 - index, DateTimeUnit.WEEK)
            HeatmapWeek(
                monday = monday,
                isGoalMet = isWeeklyGoalMet(monday, totals),
                days =
                    List(DAYS_IN_WEEK) { offset ->
                        val date = monday.plus(offset, DateTimeUnit.DAY)
                        val progress = totals[date]?.let(::progressOf) ?: 0.0
                        val mark =
                            when {
                                date > today -> HeatmapMark.FUTURE
                                progress > 0 -> HeatmapMark.ENTRY
                                else -> HeatmapMark.EMPTY
                            }
                        HeatmapDay(date = date, progress = progress, mark = mark)
                    },
            )
        }
    return HabitHeatmap(today = today, weeks = weeks, isFullStreakWeek = isFullStreakWeek)
}

/** Spoken summary of the grid, because it is only drawn. */
internal fun HabitHeatmap.description(): UiText {
    val entries = weeks.sumOf { week -> week.days.count { it.mark == HeatmapMark.ENTRY } }
    val goalWeeks = weeks.count { it.isGoalMet }
    val period = uiTextFor(weeks.size, Res.plurals.grid_weeks)
    val days = uiTextFor(entries, Res.plurals.grid_days)
    return if (goalWeeks == 0) {
        uiText(Res.string.grid_description, period, days)
    } else {
        uiText(Res.string.grid_description_with_goal, period, days, uiTextFor(goalWeeks, Res.plurals.grid_goals))
    }
}
