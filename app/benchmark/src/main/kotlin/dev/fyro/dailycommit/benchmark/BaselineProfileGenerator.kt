package dev.fyro.dailycommit.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Records which code the app needs to start and for the most common actions. Run it with `just baseline-profile`. */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = targetAppId, includeInStartupProfile = true) {
            // Only the last iteration counts, and by then the habits are there.
            createHabits()
            killProcess()
            startWithHabits()
        }

    @Test
    fun commonActions() =
        rule.collect(packageName = targetAppId) {
            createHabits()
            killProcess()
            startWithHabits()
            checkOffFirstHabit()
            scrollHabits()
            openAndCloseDetails()
            openAndCloseForm()
            openAndCloseSettings()
        }
}
