package dev.fyro.dailycommit.reminders

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.components.toImageVector
import dev.fyro.dailycommit.model.Habit

// The proportions of the badge in the app: a 22 dp icon in a 44 dp box with a radius of 12 dp.
private const val BADGE_SIZE_DP = 44f
private const val ICON_SIZE_DP = 22f
private const val RADIUS_DP = 12f

// The onPrimary color of each theme.
private val ICON_COLOR_DARK = Color(0xFF101012)
private val ICON_COLOR_LIGHT = Color.White

/** The icon of [habit] on its color, for places that Compose cannot draw. */
internal fun habitBadge(
    habit: Habit,
    darkTheme: Boolean,
    density: Float,
): Bitmap {
    val size = (BADGE_SIZE_DP * density).toInt()
    val bitmap = createBitmap(size, size)
    val inset = (BADGE_SIZE_DP - ICON_SIZE_DP) / 2
    val iconColor = if (darkTheme) ICON_COLOR_DARK else ICON_COLOR_LIGHT
    Canvas(bitmap).withScale(size / BADGE_SIZE_DP, size / BADGE_SIZE_DP) {
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = habit.color.toAccentColor(darkTheme).toArgb() }
        drawRoundRect(0f, 0f, BADGE_SIZE_DP, BADGE_SIZE_DP, RADIUS_DP, RADIUS_DP, background)
        withTranslation(inset, inset) {
            drawIcon(habit.icon.toImageVector(), iconColor)
        }
    }
    return bitmap
}

/** Draws the outlines of a Lucide icon with the size [ICON_SIZE_DP]. */
private fun Canvas.drawIcon(
    icon: ImageVector,
    color: Color,
) {
    val scale = ICON_SIZE_DP / icon.viewportWidth
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    withScale(scale, scale) {
        for (path in icon.root.filterIsInstance<VectorPath>()) {
            paint.strokeWidth = path.strokeLineWidth
            drawPath(path.pathData.toPath().asAndroidPath(), paint)
        }
    }
}
