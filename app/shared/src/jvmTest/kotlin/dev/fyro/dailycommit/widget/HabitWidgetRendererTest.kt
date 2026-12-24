package dev.fyro.dailycommit.widget

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.components.toAccentColor
import dev.fyro.dailycommit.domain.dailyTotals
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitWidgetRendererTest {
    private val renderer = HabitWidgetRenderer(FontFamily.SansSerif, FontFamily.Monospace, fontFamilyResolver())
    private val density = Density(2f)
    private val locales = LocaleList("en")
    private val today = LocalDate(2026, 12, 23)
    private val habit = Habit(name = "Read a few pages of a long book", color = HabitColor.LAVENDER)

    /** From a small phone in landscape to a large one, and one of a tablet. */
    private val sizes =
        listOf(110 to 40, 150 to 90, 250 to 56, 360 to 102, 150 to 180, 180 to 220, 360 to 200, 390 to 330, 800 to 260)
            .map { [width, height] -> DpSize(width.dp, height.dp) }

    private fun widget(vararg days: Int): HabitWidget {
        val entries =
            days.map { HabitCompletion(habitId = habit.id, date = LocalDate(2026, 12, it), value = Fixed.ONE) }
        return runBlocking { loadHabitWidget(habit, habit.dailyTotals(entries), today, TimeZone.UTC) }
    }

    @Test
    fun buttonIsInsideTheWidgetInEverySize() {
        for (size in sizes) {
            for (fontScale in listOf(1f, 2f)) {
                val image = renderer.render(widget(22), size, Density(2f, fontScale), darkTheme = true, locales)
                val button = assertNotNull(image.button)

                assertEquals((size.width.value * 2).toInt(), image.bitmap.width)
                assertEquals((size.height.value * 2).toInt(), image.bitmap.height)
                assertTrue(button.left >= 0.dp && button.top >= 0.dp, "$size: $button")
                assertTrue(button.right <= size.width && button.bottom <= size.height, "$size: $button")
                assertTrue(button.right - button.left >= 44.dp, "$size: $button")
            }
        }
    }

    @Test
    fun buttonIsSolidUntilTodayIsDone() {
        for (darkTheme in listOf(true, false)) {
            val accent = habit.color.toAccentColor(darkTheme)
            for (size in sizes) {
                assertColor(accent, colorOfButton(widget(22), size, darkTheme))
                assertColor(accent.copy(alpha = 0.10f), colorOfButton(widget(22, 23), size, darkTheme))
            }
        }
    }

    @Test
    fun nothingTouchesTheEdges() {
        for (size in sizes) {
            val image = renderer.render(widget(20, 21, 22, 23), size, density, darkTheme = false, locales)
            val pixels = image.bitmap.toPixelMap()
            val inset = 13.dp.value.toInt() * 2
            for (y in 0 until pixels.height) {
                for (x in (0 until inset) + (pixels.width - inset until pixels.width)) {
                    assertEquals(0f, pixels[x, y].alpha, "$size at $x, $y")
                }
            }
        }
    }

    @Test
    fun widgetWithoutAHabitIsOneLargeButton() {
        for (size in sizes) {
            for (wasDeleted in listOf(true, false)) {
                val widget = runBlocking { loadWidgetWithoutHabit(wasDeleted) }
                val image = renderer.render(widget, size, density, darkTheme = true, locales)

                assertNull(image.button)
                assertTrue(image.bitmap.hasContent(), "$size")
            }
        }
    }

    private fun colorOfButton(
        widget: HabitWidget,
        size: DpSize,
        darkTheme: Boolean,
    ): Color {
        val image = renderer.render(widget, size, density, darkTheme, locales)
        val button = assertNotNull(image.button)
        // Next to the left edge, where neither the icon nor the round corner is.
        return image.bitmap.toPixelMap()[
            (button.left.value * 2).toInt() + 6,
            ((button.top + button.bottom).value).toInt(),
        ]
    }

    private fun assertColor(
        expected: Color,
        actual: Color,
    ) {
        val differences =
            listOf(Color::red, Color::green, Color::blue, Color::alpha).map { abs(it(expected) - it(actual)) }
        assertTrue(differences.max() < 0.04f, "Expected $expected but was $actual")
    }

    private fun ImageBitmap.hasContent(): Boolean {
        val pixels: PixelMap = toPixelMap()
        return (0 until height).any { y -> (0 until width).any { x -> pixels[x, y].alpha > 0f } }
    }
}

/** The one of the composition, because a scene also sets up text on the desktop. */
internal fun fontFamilyResolver(): FontFamily.Resolver {
    lateinit var resolver: FontFamily.Resolver
    ImageComposeScene(width = 1, height = 1) { resolver = LocalFontFamilyResolver.current }.close()
    return resolver
}
