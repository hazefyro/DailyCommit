package dev.fyro.dailycommit.backup

import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * Raise it with every change to the file that an older app cannot read, such as a new field, icon
 * or color. The current app must still read all older versions.
 */
private const val FORMAT_VERSION = 2

// Calculations with weeks and streaks fail at the far ends of LocalDate.
private val SUPPORTED_YEARS = 1..9999

sealed interface BackupContent {
    data class Valid(
        val data: HabitData,
    ) : BackupContent

    /** Not an export, or only a part of one. */
    data object Damaged : BackupContent

    /** Written by a later version of the app. */
    data object NewerFormat : BackupContent
}

@Serializable
private data class BackupVersion(
    val formatVersion: Int,
)

@Serializable
private data class BackupDocument(
    val formatVersion: Int,
    val exportedAt: Instant,
    val habits: List<Habit>,
    val completions: List<HabitCompletion>,
)

private val backupJson = Json { encodeDefaults = true }
private val versionJson = Json { ignoreUnknownKeys = true }

fun HabitData.toBackupText(exportedAt: Instant): String =
    backupJson.encodeToString(BackupDocument(FORMAT_VERSION, exportedAt, habits, completions))

fun readBackup(text: String): BackupContent =
    try {
        if (versionJson.decodeFromString<BackupVersion>(text).formatVersion > FORMAT_VERSION) {
            BackupContent.NewerFormat
        } else {
            val document = backupJson.decodeFromString<BackupDocument>(text)
            BackupContent.Valid(HabitData(document.habits, document.completions).also(HabitData::requireConsistent))
        }
    } catch (_: IllegalArgumentException) {
        BackupContent.Damaged
    }

/**
 * Rejects data from outside that the app could never create and could not show.
 *
 * @throws IllegalArgumentException when there is such data.
 */
fun HabitData.requireConsistent() {
    require(habits.distinctBy(Habit::id).size == habits.size) { "Habits must have unique IDs." }
    require(completions.distinctBy(HabitCompletion::id).size == completions.size) { "Entries must have unique IDs." }
    require(completions.all { it.date.year in SUPPORTED_YEARS }) { "Entries must have a date from the calendar." }
}
