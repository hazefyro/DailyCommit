package dev.fyro.dailycommit.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val ITERATIONS = 10

/** Measures the release build with and without its Baseline Profile. Run it with `just benchmark`. */
@RunWith(AndroidJUnit4::class)
class AppBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun startupWithoutProfile() = measureStartup(CompilationMode.None())

    @Test
    fun startupWithProfile() = measureStartup(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test
    fun scrollWithoutProfile() = measureScroll(CompilationMode.None())

    @Test
    fun scrollWithProfile() = measureScroll(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun measureStartup(compilationMode: CompilationMode) =
        rule.measureRepeated(
            packageName = targetAppId,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilationMode,
            startupMode = StartupMode.COLD,
            iterations = ITERATIONS,
            setupBlock = { createHabits() },
        ) {
            startWithHabits()
        }

    private fun measureScroll(compilationMode: CompilationMode) =
        rule.measureRepeated(
            packageName = targetAppId,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compilationMode,
            startupMode = StartupMode.WARM,
            iterations = ITERATIONS,
            setupBlock = {
                createHabits()
                startWithHabits()
            },
        ) {
            scrollHabits()
        }
}
