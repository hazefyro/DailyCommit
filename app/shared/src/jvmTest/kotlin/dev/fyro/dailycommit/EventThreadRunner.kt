package dev.fyro.dailycommit

import org.junit.runner.notification.RunNotifier
import org.junit.runners.BlockJUnit4ClassRunner
import org.junit.runners.model.FrameworkMethod
import java.awt.EventQueue

/**
 * Runs whole tests, with their constructor, on the AWT event thread, like the desktop app.
 *
 * Compose tidies its list of element positions on that thread shortly after a layout. A test that draws on another
 * thread changes the list at the same time when a frame is slow, and fails with "LayoutNode not found in RectList".
 */
class EventThreadRunner(
    testClass: Class<*>,
) : BlockJUnit4ClassRunner(testClass) {
    override fun runChild(
        method: FrameworkMethod,
        notifier: RunNotifier,
    ) = EventQueue.invokeAndWait { super.runChild(method, notifier) }
}
