package dev.fyro.dailycommit.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import dev.fyro.dailycommit.dailyCommitColors
import dev.fyro.dailycommit.model.HabitColor
import kotlin.test.Test
import kotlin.test.assertTrue

class HabitContrastTest {
    @Test
    fun textAndControlsOnNeutralSurfaces() {
        for (dark in listOf(true, false)) {
            val scheme = dailyCommitColors(dark)
            val surfaces =
                listOf(
                    scheme.surface,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                    scheme.surfaceVariant,
                )
            checkContrast(scheme.onPrimary, scheme.primary, 7f)
            for (surface in surfaces) {
                checkContrast(scheme.onSurface, surface, 7f)
                checkContrast(scheme.onSurfaceVariant, surface, 7f)
                checkContrast(scheme.outline, surface, 3f)
            }
        }
    }

    @Test
    fun habitButtonsBadgesAndGridCells() {
        for (dark in listOf(true, false)) {
            val scheme = dailyCommitColors(dark)
            val textMinimum = if (dark) 7f else 4.5f
            for (habit in HabitColor.entries) {
                val accent = habit.toAccentColor(dark)
                checkContrast(scheme.onPrimary, accent, textMinimum)
                for (surface in listOf(scheme.surface, scheme.surfaceContainer, scheme.surfaceContainerHigh)) {
                    checkContrast(accent, surface, textMinimum)
                    val badge = accent.copy(alpha = HABIT_BADGE_ALPHA).compositeOver(surface)
                    checkContrast(accent, badge, textMinimum)
                }
                for (progress in listOf(0.1, 0.25, 0.5, 0.75, 1.0)) {
                    val cell = progressColor(progress, accent, dark).compositeOver(scheme.surfaceContainer)
                    checkContrast(cell, scheme.surfaceContainer, 3f)
                    checkContrast(cell, scheme.surfaceVariant, 3f)
                }
            }
        }
    }

    @Test
    fun gridMarksOnCardsAndGoalWeeks() {
        for (dark in listOf(true, false)) {
            val scheme = dailyCommitColors(dark)
            checkContrast(scheme.outline, scheme.surfaceContainer, 3f)
            for (habit in HabitColor.entries) {
                val accent = habit.toAccentColor(dark)
                val goalWeek = accent.copy(alpha = goalWeekAlpha(dark)).compositeOver(scheme.surfaceContainer)
                checkContrast(scheme.onSurfaceVariant, goalWeek, 3f)
                for (progress in listOf(0.1, 0.25, 0.5, 0.75, 1.0)) {
                    checkContrast(progressColor(progress, accent, dark).compositeOver(goalWeek), goalWeek, 3f)
                }
            }
        }
    }

    private fun checkContrast(
        foreground: Color,
        background: Color,
        minimum: Float,
    ) {
        val a = foreground.luminance()
        val b = background.luminance()
        val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
        assertTrue(contrast >= minimum, "$foreground on $background has contrast $contrast, expected at least $minimum")
    }
}
