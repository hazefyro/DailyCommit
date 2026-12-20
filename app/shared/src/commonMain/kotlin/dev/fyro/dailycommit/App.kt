package dev.fyro.dailycommit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.components.ContributionGrid
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

@Composable
@Preview
fun App() {
    val today = remember { Clock.System.todayIn(TimeZoneContext.System.currentTimeZone()) }
    val mockProgress = remember(today) { buildMockProgress(today) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .safeContentPadding()
                        .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = "DailyCommit",
                    style = MaterialTheme.typography.headlineMedium,
                )
                ContributionGrid(
                    progressByDate = mockProgress,
                    accentColor = Color(0xFF2EA043),
                    endDate = today,
                    weeks = 20,
                )
            }
        }
    }
}

private fun buildMockProgress(today: LocalDate): Map<LocalDate, Double> {
    val intensities = listOf(0.0, 0.2, 0.45, 0.7, 1.0, 1.0, 0.0, 0.8, 0.35, 0.0, 1.0)
    return buildMap {
        for (daysAgo in 0 until 140) {
            val intensity = intensities[(daysAgo * 3 + daysAgo / 7) % intensities.size]
            if (intensity > 0.0) {
                put(today.minus(daysAgo, DateTimeUnit.DAY), intensity)
            }
        }
    }
}
