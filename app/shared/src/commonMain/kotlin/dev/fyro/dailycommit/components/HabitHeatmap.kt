package dev.fyro.dailycommit.components

import androidx.compose.runtime.Immutable
import dev.fyro.dailycommit.domain.completedWeeks
import dev.fyro.dailycommit.domain.progressByDate
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import dev.fyro.dailycommit.model.HabitFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal const val DAYS_IN_WEEK = 7

internal enum class HeatmapMark {
    ENTRY,

    /** No entry on a day of a daily habit. */
    EMPTY,

    /** No entry on a day that did not ask for one. */
    DOT,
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
)

/**
 * The last [weekCount] weeks, Monday to Sunday, ending with the week of [today].
 *
 * @param trackedSince the first day that could have been missed, see `firstTrackedDate`.
 */
internal fun Habit.heatmap(
    completions: List<HabitCompletion>,
    trackedSince: LocalDate,
    today: LocalDate,
    weekCount: Int,
): HabitHeatmap {
    val progressByDate = progressByDate(completions)
    val goalWeeks = completedWeeks(completions)
    val currentMonday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

    val weeks =
        List(weekCount) { index ->
            val monday = currentMonday.minus(weekCount - 1 - index, DateTimeUnit.WEEK)
            HeatmapWeek(
                monday = monday,
                isGoalMet = monday in goalWeeks,
                days =
                    List(DAYS_IN_WEEK) { offset ->
                        val date = monday.plus(offset, DateTimeUnit.DAY)
                        val progress = progressByDate[date] ?: 0.0
                        val mark =
                            when {
                                date > today -> HeatmapMark.FUTURE
                                progress > 0 -> HeatmapMark.ENTRY
                                frequency == HabitFrequency.Daily && date >= trackedSince -> HeatmapMark.EMPTY
                                else -> HeatmapMark.DOT
                            }
                        HeatmapDay(date = date, progress = progress, mark = mark)
                    },
            )
        }
    return HabitHeatmap(today = today, weeks = weeks)
}

/** Spoken summary, because the grid itself is only drawn. */
internal fun HabitHeatmap.description(): String {
    val entries = weeks.sumOf { week -> week.days.count { it.mark == HeatmapMark.ENTRY } }
    val goalWeeks = weeks.count { it.isGoalMet }
    val days = if (entries == 1) "1 day with an entry" else "$entries days with an entry"
    val goals =
        when (goalWeeks) {
            0 -> ""
            1 -> ", weekly goal met once"
            else -> ", weekly goal met $goalWeeks times"
        }
    return "Last ${weeks.size} weeks: $days$goals"
}
