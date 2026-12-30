package dev.fyro.dailycommit.sync

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.repository.HabitChanges
import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.SyncProgress
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlin.uuid.Uuid

private const val CONNECT_TIMEOUT_MILLIS = 5_000L
private const val ANSWER_TIMEOUT_MILLIS = 30_000L

/** The device to sync with, as pairing stored it. It is not a data class, so that its text never shows the [key]. */
class SyncServer(
    val id: Uuid,
    /** For example `https://192.168.1.10:8443`. */
    val url: String,
    val key: String,
)

sealed interface SyncResult {
    /** Both devices have the same data, apart from changes made during the sync. */
    data object Done : SyncResult

    /** The server is off, on another network or has a problem, or something else answers there. Try again later. */
    data object Unreachable : SyncResult

    /** The server does not know the key, for example because this device was removed there. */
    data object NotPaired : SyncResult

    /** One of the two apps is too old: this one if [serverVersion] is higher than [SYNC_PROTOCOL_VERSION]. */
    data class OtherVersion(
        val serverVersion: Int,
    ) : SyncResult

    /** One side sent something that the other one cannot save. Trying again does not help. */
    data object Rejected : SyncResult
}

/** Exchanges changes with a server. The [client] decides how to connect, for example which certificates to trust. */
class SyncClient(
    private val repository: HabitRepository,
    client: HttpClient,
) {
    private val client =
        client.config {
            expectSuccess = false
            followRedirects = false
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
                socketTimeoutMillis = ANSWER_TIMEOUT_MILLIS
            }
        }

    /** Two syncs at the same time would only send the same changes twice. */
    private val mutex = Mutex()

    /**
     * Sends the changes made here and saves the ones made there, page by page. The progress is saved after each page,
     * so a sync that stops at any point leaves valid data, and the next one continues there.
     */
    suspend fun sync(server: SyncServer): SyncResult =
        mutex.withLock {
            exchangePages(server, repository.getSyncProgress(server.id)) ?: exchangePages(server, SyncProgress())
                ?: SyncResult.Rejected
        }

    /** Returns null when the server does not know the checkpoint, so the sync has to start again from zero. */
    private suspend fun exchangePages(
        server: SyncServer,
        start: SyncProgress,
    ): SyncResult? {
        var step: Step = Step.Next(start, received = HabitData())
        while (true) {
            step =
                when (step) {
                    is Step.Next -> exchangePage(server, step.progress, step.received)
                    is Step.End -> return step.result
                }
        }
    }

    /** Leaves out the records [received] with the page before, because the server has exactly the same ones. */
    private suspend fun exchangePage(
        server: SyncServer,
        progress: SyncProgress,
        received: HabitData,
    ): Step {
        val page = repository.getChanges(progress.sentRevision, PAGE_SIZE)
        val request = SyncRequest(progress.checkpoint, progress.receivedRevision, page.data - received)
        return when (val answer = send(server, request)) {
            is Answer.Failure -> Step.End(answer.result)
            Answer.UnknownCheckpoint -> Step.End(null)
            is Answer.Changes -> finishPage(server, page, answer.response)
        }
    }

    private suspend fun finishPage(
        server: SyncServer,
        page: HabitChanges,
        response: SyncResponse,
    ): Step {
        if (!repository.saveReceived(response.changes)) return Step.End(SyncResult.Rejected)
        val progress = SyncProgress(page.lastRevision, response.lastRevision, response.checkpoint)
        repository.saveSyncProgress(server.id, progress)
        return if (page.hasMore || response.hasMore) {
            Step.Next(progress, response.changes)
        } else {
            Step.End(SyncResult.Done)
        }
    }

    private suspend fun send(
        server: SyncServer,
        request: SyncRequest,
    ): Answer =
        try {
            val response =
                client.post {
                    url.takeFrom(server.url).appendPathSegments(SYNC_PATH)
                    header(VERSION_HEADER, SYNC_PROTOCOL_VERSION)
                    bearerAuth(server.key)
                    setBody(TextContent(encodeMessage(SyncRequest.serializer(), request), ContentType.Application.Json))
                }
            val serverVersion = response.headers[VERSION_HEADER]?.toIntOrNull()
            when {
                serverVersion == null -> {
                    Answer.Failure(SyncResult.Unreachable)
                }

                serverVersion != SYNC_PROTOCOL_VERSION -> {
                    Answer.Failure(SyncResult.OtherVersion(serverVersion))
                }

                response.status.value >= HttpStatusCode.InternalServerError.value -> {
                    Answer.Failure(SyncResult.Unreachable)
                }

                response.status.isSuccess() -> {
                    Answer.Changes(decodeResponse(response.bodyAsText()))
                }

                else -> {
                    decodeMessage(SyncError.serializer(), response.bodyAsText()).reason.toAnswer()
                }
            }
        } catch (_: IOException) {
            Answer.Failure(SyncResult.Unreachable)
        } catch (_: UnresolvedAddressException) {
            Answer.Failure(SyncResult.Unreachable)
        } catch (_: IllegalArgumentException) {
            Answer.Failure(SyncResult.Rejected)
        }
}

private sealed interface Step {
    data class Next(
        val progress: SyncProgress,
        val received: HabitData,
    ) : Step

    data class End(
        val result: SyncResult?,
    ) : Step
}

private sealed interface Answer {
    data class Changes(
        val response: SyncResponse,
    ) : Answer

    data class Failure(
        val result: SyncResult,
    ) : Answer

    data object UnknownCheckpoint : Answer
}

private fun SyncError.Reason.toAnswer(): Answer =
    when (this) {
        SyncError.Reason.UNKNOWN_CHECKPOINT -> Answer.UnknownCheckpoint
        SyncError.Reason.UNKNOWN_KEY -> Answer.Failure(SyncResult.NotPaired)
        SyncError.Reason.OTHER_VERSION, SyncError.Reason.INVALID_DATA -> Answer.Failure(SyncResult.Rejected)
    }
