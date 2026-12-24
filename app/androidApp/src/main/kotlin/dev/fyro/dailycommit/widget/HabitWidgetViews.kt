package dev.fyro.dailycommit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import dev.fyro.dailycommit.HabitLink
import dev.fyro.dailycommit.HabitLinkPage
import dev.fyro.dailycommit.R
import dev.fyro.dailycommit.isNight
import dev.fyro.dailycommit.openHabitIntent
import dev.fyro.dailycommit.settings.ThemeChoice
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val BYTES_PER_PIXEL = 4

/** Four by two on most phones, until the home screen tells the real size. */
private val DEFAULT_SIZE = DpSize(320.dp, 180.dp)

/** Everything besides the habit that changes how a widget looks. */
internal data class HabitWidgetLook(
    /** For Android 11 and older portrait comes first. Later versions pick the size that fits. */
    val sizes: List<DpSize>,
    val theme: ThemeChoice,
    val isNight: Boolean,
    val density: Float,
    val fontScale: Float,
    val locales: LocaleList,
) {
    val isDark: Boolean
        get() = if (theme == ThemeChoice.SYSTEM) isNight else theme == ThemeChoice.TRUE_BLACK
}

/** Turns a [HabitWidget] into what the home screen can show: a picture with a touch area for the button. */
internal class HabitWidgetViews(
    private val context: Context,
) {
    private val renderer = HabitWidgetRenderer(context)

    fun lookOf(
        options: Bundle?,
        theme: ThemeChoice,
    ): HabitWidgetLook {
        val configuration = context.resources.configuration
        return HabitWidgetLook(
            sizes = options?.sizes().orEmpty().ifEmpty { listOf(DEFAULT_SIZE) },
            theme = theme,
            isNight = configuration.isNight,
            density = context.resources.displayMetrics.density,
            fontScale = configuration.fontScale,
            locales = LocaleList(Locale.getDefault().toLanguageTag()),
        )
    }

    fun create(
        widgetId: Int,
        widget: HabitWidget,
        look: HabitWidgetLook,
    ): RemoteViews {
        val density = Density(look.density * scaleToFit(look), look.fontScale)
        val views = look.sizes.map { size -> createForSize(widgetId, widget, look, size, density) }
        return when {
            views.size == 1 -> {
                views.single()
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                RemoteViews(
                    look.sizes
                        .map { SizeF(it.width.value, it.height.value) }
                        .zip(views)
                        .toMap(),
                )
            }

            else -> {
                RemoteViews(views[1], views[0])
            }
        }
    }

    private fun createForSize(
        widgetId: Int,
        widget: HabitWidget,
        look: HabitWidgetLook,
        size: DpSize,
        density: Density,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, look.layout)
        views.setContentDescription(R.id.widget_content, widget.description)
        views.setOnClickPendingIntent(android.R.id.background, openIntent(widgetId, widget))

        val button =
            if (look.theme == ThemeChoice.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setContentForBothThemes(widget, look, size, density)
            } else {
                val image = renderer.render(widget, size, density, look.isDark, look.locales)
                views.setImageViewBitmap(R.id.widget_content, image.bitmap.asAndroidBitmap())
                image.button
            }
        if (widget is ActiveHabitWidget && button != null) views.setButton(widget, button, size, look.density)
        return views
    }

    /** The home screen changes the theme on its own, without running the app. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun RemoteViews.setContentForBothThemes(
        widget: HabitWidget,
        look: HabitWidgetLook,
        size: DpSize,
        density: Density,
    ): DpRect? {
        val light = renderer.render(widget, size, density, darkTheme = false, look.locales)
        val dark = renderer.render(widget, size, density, darkTheme = true, look.locales)
        setIcon(
            R.id.widget_content,
            "setImageIcon",
            Icon.createWithBitmap(light.bitmap.asAndroidBitmap()),
            Icon.createWithBitmap(dark.bitmap.asAndroidBitmap()),
        )
        return light.button
    }

    /** Lays the touch area over the drawn button. The padding around it lets touches through to the widget. */
    private fun RemoteViews.setButton(
        widget: ActiveHabitWidget,
        button: DpRect,
        size: DpSize,
        density: Float,
    ) {
        setViewPadding(
            R.id.widget_button_area,
            (button.left.value * density).roundToInt(),
            (button.top.value * density).roundToInt(),
            ((size.width - button.right).value * density).roundToInt(),
            ((size.height - button.bottom).value * density).roundToInt(),
        )
        val habitId = widget.item.habit.id
        val intent =
            when (widget.action) {
                HabitWidgetAction.SAVE_ENTRY -> context.saveEntryIntent(habitId)
                HabitWidgetAction.LOG_AMOUNT -> context.openHabitIntent(HabitLink(habitId, HabitLinkPage.NEW_ENTRY))
                HabitWidgetAction.OPEN_TODAY -> context.openHabitIntent(HabitLink(habitId, HabitLinkPage.TODAY))
            }
        setContentDescription(R.id.widget_button, widget.actionDescription)
        setOnClickPendingIntent(R.id.widget_button, intent)
        setViewVisibility(R.id.widget_button_area, View.VISIBLE)
    }

    private fun openIntent(
        widgetId: Int,
        widget: HabitWidget,
    ): PendingIntent =
        when (widget) {
            is ActiveHabitWidget -> context.openHabitIntent(HabitLink(widget.item.habit.id))
            is ArchivedHabitWidget -> context.restoreHabitIntent(widget.habitId)
            is WidgetWithoutHabit -> context.chooseHabitIntent(widgetId)
        }

    /** Below 1 when the pictures would take more memory than one screen. The system rejects 1.5 screens. */
    private fun scaleToFit(look: HabitWidgetLook): Float {
        val metrics = context.resources.displayMetrics
        val themes = if (look.theme == ThemeChoice.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 2 else 1
        val area = look.sizes.sumOf { (it.width.value * it.height.value).toDouble() } * look.density * look.density
        val bytes = area * themes * BYTES_PER_PIXEL
        val limit = metrics.widthPixels.toDouble() * metrics.heightPixels * BYTES_PER_PIXEL
        return sqrt(limit / bytes).coerceAtMost(1.0).toFloat()
    }
}

/** The background changes with the system only when the picture can do the same, or its text could disappear. */
private val HabitWidgetLook.layout: Int
    get() =
        when {
            theme == ThemeChoice.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> R.layout.habit_widget
            isDark -> R.layout.habit_widget_true_black
            else -> R.layout.habit_widget_white
        }

/** All sizes that the widget has while the phone turns, or none when the home screen does not tell. */
private fun Bundle.sizes(): List<DpSize> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val sizes =
            BundleCompat.getParcelableArrayList(this, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        if (!sizes.isNullOrEmpty()) return sizes.distinct().map { DpSize(it.width.dp, it.height.dp) }
    }
    val portrait =
        dpSize(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
    val landscape =
        dpSize(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
    return if (portrait != null && landscape != null) listOf(portrait, landscape).distinct() else emptyList()
}

private fun Bundle.dpSize(
    widthKey: String,
    heightKey: String,
): DpSize? {
    val width = getInt(widthKey)
    val height = getInt(heightKey)
    return if (width > 0 && height > 0) DpSize(width.dp, height.dp) else null
}
