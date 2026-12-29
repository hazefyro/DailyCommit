package dev.fyro.dailycommit

import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import dev.fyro.dailycommit.settings.SettingsStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val WINDOW_KEY = "window"
private val DEFAULT_SIZE = Dimension(1040, 760)

/** Moving, resizing and the full screen animation send many states in a row. */
private val SETTLE_TIME = 500.milliseconds

/** How much of the top edge has to be on a screen, so that the window can be moved with the mouse. */
private const val GRIP_WIDTH = 120
private const val GRIP_HEIGHT = 28

/** Where a window is. [bounds] are the ones it returns to when it is no longer maximized or full screen. */
internal data class SavedWindow(
    val bounds: Rectangle,
    val placement: WindowPlacement = WindowPlacement.Floating,
) {
    fun encode(): String = with(bounds) { listOf(x, y, width, height, placement.name) }.joinToString(",")

    companion object {
        fun decode(text: String): SavedWindow? {
            val parts = text.split(',')
            val numbers = parts.dropLast(1).mapNotNull(String::toIntOrNull)
            val placement = WindowPlacement.entries.firstOrNull { it.name == parts.last() }
            if (numbers.size != 4 || parts.size != 5 || placement == null) return null
            val (x, y, width, height) = numbers
            return if (width > 0 && height > 0) SavedWindow(Rectangle(x, y, width, height), placement) else null
        }
    }
}

/**
 * Returns bounds that fit one of the [screens], which are the areas without task bars and docks, the main one first.
 *
 * The window stays where it was when its top edge can be reached. Otherwise it moves to the middle of the main screen.
 */
internal fun Rectangle.fitTo(screens: List<Rectangle>): Rectangle {
    val grip = Rectangle(x, y, width, GRIP_HEIGHT)
    val screen =
        screens
            .map { it to it.intersection(grip) }
            .filter { [_, visible] -> visible.width >= minOf(GRIP_WIDTH, width) && visible.height == GRIP_HEIGHT }
            .maxByOrNull { [_, visible] -> visible.width }
            ?.first
    val area = screen ?: screens.first()
    val size = Dimension(minOf(width, area.width), minOf(height, area.height))
    return if (screen != null) Rectangle(Point(x, y), size) else size.centeredIn(area)
}

private fun Dimension.centeredIn(area: Rectangle) =
    Rectangle(area.x + (area.width - width) / 2, area.y + (area.height - height) / 2, width, height)

/** Opens the window where it was closed. */
internal class WindowMemory(
    private val storage: SettingsStorage,
    screens: List<Rectangle> = availableScreens(),
) {
    private var bounds: Rectangle
    val state: WindowState

    init {
        val saved = storage.read(WINDOW_KEY)?.let(SavedWindow::decode)
        bounds = saved?.bounds?.fitTo(screens) ?: Rectangle(DEFAULT_SIZE).fitTo(screens)
        state =
            WindowState(
                placement = saved?.placement ?: WindowPlacement.Floating,
                position =
                    if (saved != null) {
                        WindowPosition(bounds.x.dp, bounds.y.dp)
                    } else {
                        WindowPosition(Alignment.Center)
                    },
                size = DpSize(bounds.width.dp, bounds.height.dp),
            )
    }

    /** Saves the window after each change, in case the app does not end in the usual way. */
    suspend fun followChanges() =
        snapshotFlow { Triple(state.placement, state.position, state.size) }.collectLatest {
            delay(SETTLE_TIME)
            save()
        }

    @Synchronized
    fun save() {
        val position = state.position
        if (!position.isSpecified || state.isMinimized) return
        val current =
            Rectangle(
                position.x.value.roundToInt(),
                position.y.value.roundToInt(),
                state.size.width.value
                    .roundToInt(),
                state.size.height.value
                    .roundToInt(),
            )
        val placement = state.placement
        bounds =
            when {
                placement == WindowPlacement.Floating -> {
                    current
                }

                // Maximized on another screen than before
                !current.contains(Point(bounds.centerX.toInt(), bounds.centerY.toInt())) -> {
                    bounds.size
                        .centeredIn(current)
                }

                else -> {
                    bounds
                }
            }
        storage.write(WINDOW_KEY, SavedWindow(bounds, placement).encode())
    }
}

private fun availableScreens(): List<Rectangle> {
    val environment = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val main = environment.defaultScreenDevice
    return (listOf(main) + environment.screenDevices.filter { it != main }).map { screen ->
        val configuration = screen.defaultConfiguration
        val insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration)
        with(configuration.bounds) {
            Rectangle(
                x + insets.left,
                y + insets.top,
                width - insets.left - insets.right,
                height - insets.top - insets.bottom,
            )
        }
    }
}
