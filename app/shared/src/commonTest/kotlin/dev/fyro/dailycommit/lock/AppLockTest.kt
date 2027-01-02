package dev.fyro.dailycommit.lock

import dev.fyro.dailycommit.settings.SettingsStore
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class AppLockTest {
    private val store = SettingsStore()
    private var hasScreenLock = true

    private var uptime = 1.hours

    private fun startApp() = AppLock(store, hasScreenLock = { hasScreenLock }, uptime = { uptime })

    private fun AppLock.leaveFor(duration: Duration) {
        onLeave()
        uptime += duration
        onReturn()
    }

    private val isOn get() = store.settings.value.isAppLockOn

    @Test
    fun theAppStaysOpenUntilTheLockIsTurnedOn() {
        val lock = startApp()
        lock.leaveFor(Duration.ZERO)
        assertFalse(lock.isLocked)
    }

    @Test
    fun theAppLocksAtTheStartAndAfterLeaving() {
        store.setAppLock(true)
        val lock = startApp()
        assertTrue(lock.isLocked)

        lock.confirm()
        assertFalse(lock.isLocked)

        lock.leaveFor(Duration.ZERO)
        assertTrue(lock.isLocked)
        lock.cancel()
        assertTrue(lock.isLocked)
    }

    @Test
    fun theSettingChangesOnlyAfterTheOwnerIsConfirmed() {
        val lock = startApp()
        for (setting in listOf(true, false)) {
            lock.requestSetting(setting)
            lock.cancel()
            lock.confirm()
            assertTrue(isOn != setting)

            lock.requestSetting(setting)
            assertTrue(isOn != setting)
            lock.confirm()
            assertTrue(isOn == setting)
            assertFalse(lock.isLocked)
        }
    }

    @Test
    fun theAppStaysOpenForTheChosenTime() {
        store.setAppLock(true)
        store.setAutoLockDelay(AutoLockDelay.FIVE_MINUTES)
        val lock = startApp()
        assertTrue(lock.isLocked)
        lock.leaveFor(1.minutes)
        assertTrue(lock.isLocked)

        lock.confirm()
        // Each time away counts on its own.
        repeat(3) { lock.leaveFor(5.minutes - 1.seconds) }
        assertFalse(lock.isLocked)

        lock.leaveFor(5.minutes)
        assertTrue(lock.isLocked)
    }

    /** Android 10 and older ask on a screen of their own, so the user leaves the app for it. */
    @Test
    fun theSettingCanChangeAfterLeavingTheAppToConfirm() {
        store.setAppLock(true)
        val lock = startApp()
        lock.confirm()

        lock.requestSetting(false)
        lock.leaveFor(Duration.ZERO)
        assertTrue(lock.isLocked)
        lock.confirm()

        assertFalse(isOn)
        assertFalse(lock.isLocked)
    }

    @Test
    fun aDeviceWithoutAScreenLockIsNotLockedOut() {
        store.setAppLock(true)
        hasScreenLock = false
        assertFalse(startApp().isLocked)
    }
}
