package dev.fyro.dailycommit.sync

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.backup.requireConsistent
import dev.fyro.dailycommit.repository.HabitRepository
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

/**
 * Raise it with every change to the messages that an older app cannot read, such as a new field, icon or color.
 * Devices with different versions do not sync.
 */
const val SYNC_PROTOCOL_VERSION = 1

internal const val SYNC_PATH = "sync"

/** In every request and every answer, so that both sides check it before they read anything else. */
internal const val VERSION_HEADER = "DailyCommit-Sync-Version"

/** The most records of one device in one message. */
internal const val PAGE_SIZE = 1_000

@Serializable
internal data class SyncRequest(
    /** From the last answer that arrived. Null starts again from zero. */
    val checkpoint: Uuid?,
    /** The device has every change of the server up to this revision. */
    val receivedRevision: Long,
    val changes: HabitData,
)

@Serializable
internal data class SyncResponse(
    val checkpoint: Uuid,
    /** The device now has every change of the server up to this revision. */
    val lastRevision: Long,
    val hasMore: Boolean,
    val changes: HabitData,
)

@Serializable
internal data class SyncError(
    val reason: Reason,
) {
    enum class Reason {
        OTHER_VERSION,
        UNKNOWN_KEY,

        /** The database of the server was replaced by an older copy, so the device has to start again from zero. */
        UNKNOWN_CHECKPOINT,
        INVALID_DATA,
    }
}

private val syncJson = Json { encodeDefaults = true }

internal fun <T> encodeMessage(
    serializer: KSerializer<T>,
    message: T,
): String = syncJson.encodeToString(serializer, message)

/** @throws IllegalArgumentException when [text] is not such a message. */
internal fun <T> decodeMessage(
    serializer: KSerializer<T>,
    text: String,
): T = syncJson.decodeFromString(serializer, text)

/** @throws IllegalArgumentException when [text] is not a request, or an import would reject its records. */
internal fun decodeRequest(text: String): SyncRequest =
    decodeMessage(SyncRequest.serializer(), text).also { it.changes.requireConsistent() }

/** @throws IllegalArgumentException when [text] is not a response, or an import would reject its records. */
internal fun decodeResponse(text: String): SyncResponse =
    decodeMessage(SyncResponse.serializer(), text).also { it.changes.requireConsistent() }

/** These changes without the records that the other device just sent, because it has exactly the same ones. */
internal operator fun HabitData.minus(sent: HabitData): HabitData =
    HabitData(habits = habits - sent.habits.toSet(), completions = completions - sent.completions.toSet())

/** Merges [changes] from another device. Returns false, and changes nothing, when they cannot be saved. */
internal suspend fun HabitRepository.saveReceived(changes: HabitData): Boolean =
    try {
        importData(changes)
        true
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: ArithmeticException) {
        // The entries of both devices add up to a day that is too large.
        false
    }
