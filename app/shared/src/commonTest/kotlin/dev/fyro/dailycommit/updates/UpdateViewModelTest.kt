package dev.fyro.dailycommit.updates

import dev.fyro.dailycommit.settings.InMemorySettingsStorage
import dev.fyro.dailycommit.settings.SettingsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateViewModelTest {
    private var now = Instant.parse("2026-12-24T12:00:00Z")
    private var answer: ReleaseAnswer = ReleaseAnswer.Latest("v0.2.0")
    private var requests = 0
    private val storage = InMemorySettingsStorage()

    @Test
    fun showsANewerVersionAlsoAfterARestartWithoutAskingAgain() =
        test {
            val viewModel = viewModel()
            viewModel.checkIfDue()
            assertEquals("0.2.0", viewModel.uiState.value.availableVersion)

            val restarted = viewModel()
            restarted.checkIfDue()
            assertEquals("0.2.0", restarted.uiState.value.availableVersion)
            assertEquals(1, requests)
        }

    @Test
    fun showsNothingForTheCurrentVersion() =
        test {
            val viewModel = viewModel(currentVersion = "0.2.0")
            viewModel.checkIfDue()

            assertEquals(1, requests)
            assertEquals(UpdateUiState(), viewModel.uiState.value)
        }

    @Test
    fun updatingTheAppRemovesTheNotice() =
        test {
            viewModel().checkIfDue()

            assertNull(viewModel(currentVersion = "0.2.0").uiState.value.availableVersion)
        }

    @Test
    fun asksAtMostOnceADay() =
        test {
            val viewModel = viewModel()
            viewModel.checkIfDue()
            now += 24.hours - 1.minutes
            viewModel.checkIfDue()
            assertEquals(1, requests)

            now += 1.minutes
            viewModel.checkIfDue()
            assertEquals(2, requests)
        }

    @Test
    fun asksAgainWhenTheClockWasSetBack() =
        test {
            val viewModel = viewModel()
            viewModel.checkIfDue()
            now -= 48.hours
            viewModel.checkIfDue()

            assertEquals(2, requests)
        }

    @Test
    fun anErrorStaysSilentAndCountsAsTheCheckOfTheDay() =
        test {
            val viewModel = viewModel()
            viewModel.checkIfDue()
            now += 24.hours
            answer = ReleaseAnswer.Refused
            viewModel.checkIfDue()
            viewModel.checkIfDue()

            assertEquals(2, requests)
            assertEquals(UpdateUiState(availableVersion = "0.2.0"), viewModel.uiState.value)
        }

    @Test
    fun withoutANetworkItAsksAgainTheNextTime() =
        test {
            answer = ReleaseAnswer.Unreachable
            val viewModel = viewModel()
            viewModel.checkIfDue()
            assertEquals(UpdateUiState(), viewModel.uiState.value)

            answer = ReleaseAnswer.Latest("v0.2.0")
            viewModel.checkIfDue()
            assertEquals("0.2.0", viewModel.uiState.value.availableVersion)
        }

    @Test
    fun turnedOffItAsksOnlyWhenTheUserDoes() =
        test {
            val viewModel = viewModel()
            viewModel.setAutomatic(false)
            viewModel.checkIfDue()
            viewModel().checkIfDue()
            assertEquals(0, requests)

            viewModel.checkNow()
            assertEquals(1, requests)
            assertEquals(UpdateUiState(availableVersion = "0.2.0", isAutomatic = false), viewModel.uiState.value)
        }

    @Test
    fun checkNowIgnoresTheLimitAndTellsTheResult() =
        test {
            val viewModel = viewModel(currentVersion = "0.2.0")
            viewModel.checkNow()
            assertEquals(UpdateMessage.UP_TO_DATE, viewModel.uiState.value.message)

            for (failure in listOf(ReleaseAnswer.Refused, ReleaseAnswer.Unreachable)) {
                viewModel.dismissMessage()
                assertNull(viewModel.uiState.value.message)
                answer = failure
                viewModel.checkNow()
                assertEquals(UpdateMessage.FAILED, viewModel.uiState.value.message)
            }
            assertEquals(3, requests)
        }

    @Test
    fun checkNowDuringASilentCheckTellsItsResult() =
        test {
            val response = CompletableDeferred<ReleaseAnswer>()
            val viewModel = viewModel(source = { response.also { requests++ }.await() })
            viewModel.checkIfDue()
            viewModel.checkNow()
            assertTrue(viewModel.uiState.value.isChecking)

            response.complete(ReleaseAnswer.Unreachable)
            assertFalse(viewModel.uiState.value.isChecking)
            assertEquals(UpdateMessage.FAILED, viewModel.uiState.value.message)
            assertEquals(1, requests)
        }

    private fun test(body: suspend CoroutineScope.() -> Unit) =
        runTest(UnconfinedTestDispatcher()) { backgroundScope.body() }

    private fun CoroutineScope.viewModel(
        currentVersion: String = "0.1.0",
        source: ReleaseSource =
            ReleaseSource {
                requests++
                answer
            },
    ) = UpdateViewModel(
        currentVersion = currentVersion,
        source = source,
        store = SettingsStore(storage),
        clock =
            object : Clock {
                override fun now() = now
            },
        scope = this,
    )
}
