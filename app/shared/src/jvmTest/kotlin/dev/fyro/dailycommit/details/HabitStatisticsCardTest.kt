package dev.fyro.dailycommit.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.EventThreadRunner
import dev.fyro.dailycommit.domain.DailyTotals
import dev.fyro.dailycommit.domain.StatisticsPeriod
import dev.fyro.dailycommit.domain.statistics
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val FRAME_NANOS = 16_000_000L
private const val WIDTH = 400
private const val HEIGHT = 700
private val ACCENT = Color(0xFF00FF00)

@OptIn(InternalComposeTracingApi::class)
@RunWith(EventThreadRunner::class)
class HabitStatisticsCardTest {
    private val habit = Habit(name = "Read")
    private val today = LocalDate(2026, 12, 24)
    private val since = LocalDate(2026, 10, 1)
    private var totals: DailyTotals by mutableStateOf(
        List(20) { today.minus(it + 1, DateTimeUnit.DAY) to Fixed.ONE }.toMap(),
    )
    private var period by mutableStateOf(StatisticsPeriod.LAST_YEAR)
    private var spaceAbove by mutableStateOf(0.dp)
    private var time = 0L
    private val scene =
        ImageComposeScene(WIDTH, HEIGHT, Density(1f), Dispatchers.Unconfined) {
            DailyCommitTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Spacer(modifier = Modifier.height(spaceAbove))
                    HabitStatisticsCard(
                        habit = habit,
                        statistics = assertNotNull(habit.statistics(totals, period, since, today)),
                        accentColor = ACCENT,
                        onSelectPeriod = { period = it },
                    )
                }
            }
        }

    @AfterTest
    fun close() {
        Composer.setTracer(null)
        scene.close()
    }

    @Test
    fun aScreenReaderReadsEveryBarThatCounts() {
        draw()

        assertEquals(
            listOf("October 2026, 0 of 31 days", "November 2026, 0 of 30 days", "December 2026, 20 of 23 days"),
            descriptions().filter { " of " in it },
        )
    }

    @Test
    fun anotherPeriodChangesTheWholeCard() {
        draw()
        assertTrue("20 of 84 days" in texts())

        select("Last 30 days")

        assertEquals(StatisticsPeriod.LAST_30_DAYS, period)
        assertTrue("20 of 29 days" in texts())
        assertTrue("Days done per 5 days" in texts())
        assertEquals(6, descriptions().count { " of " in it })
        assertTrue(accentPixels() > 1_000, "The bars did not grow")
    }

    @Test
    fun aNewEntryRaisesItsBar() {
        draw()
        val before = accentPixels()

        totals = totals + (today to Fixed.ONE)
        draw()

        assertTrue("December 2026, 21 of 24 days" in descriptions())
        assertTrue(accentPixels() > before)
    }

    @Test
    fun barsGrowOnlyOnceTheyAreSeen() {
        spaceAbove = HEIGHT.dp
        draw()
        spaceAbove = 0.dp
        draw(frames = 2)
        val atFirst = accentPixels()
        draw()

        assertTrue(accentPixels() > atFirst + 1_000)
    }

    @Test
    fun aFrameOfTheAnimationComposesNothingInTheChart() {
        draw()
        val composed = mutableListOf<String>()
        Composer.setTracer(
            object : CompositionTracer {
                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) {
                    composed += info.substringBefore(" (").substringAfterLast('.')
                }

                override fun traceEventEnd() = Unit

                override fun isTraceInProgress() = true
            },
        )
        select("Last 90 days", frames = 3)
        assertTrue("ChartColumn" in composed)

        composed.clear()
        draw()

        assertEquals(emptyList(), composed.filter { it in setOf("HabitStatisticsCard", "ChartColumn", "PeriodOption") })
    }

    private fun select(
        description: String,
        frames: Int = 60,
    ) {
        val option =
            nodes().single { description in it.descriptions() && SemanticsActions.OnClick in it.config }
        assertTrue(assertNotNull(option.config[SemanticsActions.OnClick].action).invoke())
        draw(frames)
    }

    private fun nodes(): List<SemanticsNode> =
        scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

    private fun texts() =
        nodes().flatMap { node ->
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .map { it.text }
        }

    private fun descriptions() = nodes().flatMap { it.descriptions() }

    private fun SemanticsNode.descriptions() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    /** Counts what is drawn in the color of the habit in the lower half, where the chart is. */
    private fun accentPixels(): Int {
        val bitmap = Bitmap.makeFromImage(render())
        val accent = ACCENT.toArgb()
        return (HEIGHT / 3..<HEIGHT).sumOf { y -> (0..<WIDTH).count { x -> bitmap.getColor(x, y) == accent } }
    }

    private fun draw(frames: Int = 60) = repeat(frames) { render().close() }

    private fun render(): Image {
        Snapshot.sendApplyNotifications()
        time += FRAME_NANOS
        return scene.render(time)
    }
}
