package dev.fyro.dailycommit.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

private const val TIMEOUT_MILLIS = 10_000L
private const val HABIT_COUNT = 6
private const val SCROLL_EDGE_FRACTION = 5

/** The app under test. It differs from the released one, see `applicationIdSuffix` in `:app:androidApp`. */
internal val targetAppId: String
    get() = checkNotNull(InstrumentationRegistry.getArguments().getString("targetAppId")) { "Missing targetAppId" }

internal fun MacrobenchmarkScope.waitFor(selector: BySelector): UiObject2 =
    checkNotNull(device.wait(Until.findObject(selector), TIMEOUT_MILLIS)) { "Not on the screen: $selector" }

/** Starts the app and waits until the habits are there, and not only the empty screen. */
internal fun MacrobenchmarkScope.startWithHabits() {
    startActivityAndWait()
    waitFor(By.text(habitName(0)))
}

/** Opens the app and adds more habits than fit on the screen, unless an earlier run did it. */
internal fun MacrobenchmarkScope.createHabits() {
    startActivityAndWait()
    waitFor(By.text(Pattern.compile("Create first habit|${habitName(0)}")))
    if (device.hasObject(By.text(habitName(0)))) return
    repeat(HABIT_COUNT) { index ->
        waitFor(if (index == 0) By.text("Create first habit") else By.desc("New habit")).click()
        waitFor(By.clazz("android.widget.EditText")).text = habitName(index)
        waitFor(By.text("Create habit")).click()
        device.wait(Until.gone(By.text("Create habit")), TIMEOUT_MILLIS)
        device.waitForIdle()
    }
}

internal fun MacrobenchmarkScope.scrollHabits() {
    val list = waitFor(By.scrollable(true))
    // Away from the edges, where a swipe would be a system gesture.
    list.setGestureMargin(device.displayWidth / SCROLL_EDGE_FRACTION)
    list.fling(Direction.DOWN)
    device.waitForIdle()
    list.fling(Direction.UP)
    device.waitForIdle()
}

/** Checks a habit off and clears it again, so that every run starts with the same data. */
internal fun MacrobenchmarkScope.checkOffFirstHabit() {
    waitFor(By.text("Commit")).click()
    waitFor(By.text("Done")).click()
    device.wait(Until.gone(By.text("Done")), TIMEOUT_MILLIS)
}

internal fun MacrobenchmarkScope.openAndCloseDetails() {
    waitFor(By.text(habitName(0))).click()
    waitFor(By.text("Edit"))
    device.pressBack()
    waitFor(By.desc("Settings"))
}

internal fun MacrobenchmarkScope.openAndCloseForm() {
    waitFor(By.desc("New habit")).click()
    waitFor(By.text("Create habit"))
    waitFor(By.desc("Close")).click()
    device.wait(Until.gone(By.text("Create habit")), TIMEOUT_MILLIS)
}

internal fun MacrobenchmarkScope.openAndCloseSettings() {
    waitFor(By.desc("Settings")).click()
    waitFor(By.text("Theme"))
    device.pressBack()
    waitFor(By.desc("Settings"))
}

private fun habitName(index: Int) = "Habit ${index + 1}"
