package dev.fyro.dailycommit.sync

import dev.fyro.dailycommit.repository.HabitRepository
import dev.fyro.dailycommit.repository.PairedDevice
import dev.fyro.dailycommit.repository.PairedDeviceRepository
import dev.fyro.dailycommit.repository.SyncCheckpoints
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.utils.io.readBuffer
import kotlinx.io.readString
import kotlin.uuid.Uuid

private const val BEARER = "Bearer "

/** The same limit as for a file to import. */
private const val MAX_REQUEST_BYTES = 50L * 1024 * 1024

/** Lets the paired [devices] exchange their changes with the [repository]. */
fun Route.syncRoutes(
    repository: HabitRepository,
    devices: PairedDeviceRepository,
) {
    post(SYNC_PATH) {
        call.response.header(VERSION_HEADER, SYNC_PROTOCOL_VERSION)
        val device = call.request.header(HttpHeaders.Authorization)?.let { devices.findByAuthorization(it) }
        when {
            call.request.header(VERSION_HEADER) != SYNC_PROTOCOL_VERSION.toString() -> {
                call.respondError(HttpStatusCode.UpgradeRequired, SyncError.Reason.OTHER_VERSION)
            }

            device == null -> {
                call.respondError(HttpStatusCode.Unauthorized, SyncError.Reason.UNKNOWN_KEY)
            }

            else -> {
                call.exchange(device, repository, devices)
            }
        }
    }
}

private suspend fun ApplicationCall.exchange(
    device: PairedDevice,
    repository: HabitRepository,
    devices: PairedDeviceRepository,
) {
    val request = receiveRequest()
    when {
        request == null -> {
            respondError(HttpStatusCode.BadRequest, SyncError.Reason.INVALID_DATA)
        }

        !device.knows(request.checkpoint) -> {
            respondError(HttpStatusCode.Conflict, SyncError.Reason.UNKNOWN_CHECKPOINT)
        }

        !repository.saveReceived(request.changes) -> {
            respondError(HttpStatusCode.BadRequest, SyncError.Reason.INVALID_DATA)
        }

        else -> {
            val revision = if (request.checkpoint == null) 0 else request.receivedRevision
            val page = repository.getChanges(revision, PAGE_SIZE)
            // Saved last, so a database that knows the checkpoint also has everything from before it.
            val issued = Uuid.random()
            devices.saveCheckpoints(device.id, SyncCheckpoints(confirmed = request.checkpoint, issued = issued))
            val response = SyncResponse(issued, page.lastRevision, page.hasMore, page.data - request.changes)
            respondText(encodeMessage(SyncResponse.serializer(), response), ContentType.Application.Json)
        }
    }
}

/** A device without a checkpoint starts from zero, which is always possible. */
private fun PairedDevice.knows(checkpoint: Uuid?): Boolean =
    checkpoint == null || checkpoint == checkpoints.confirmed || checkpoint == checkpoints.issued

/** Returns null when the body is too large or is not a valid request. */
private suspend fun ApplicationCall.receiveRequest(): SyncRequest? {
    val body = receiveChannel().readBuffer(MAX_REQUEST_BYTES + 1)
    return try {
        if (body.size > MAX_REQUEST_BYTES) null else decodeRequest(body.readString())
    } catch (_: IllegalArgumentException) {
        null
    }
}

private suspend fun PairedDeviceRepository.findByAuthorization(header: String): PairedDevice? =
    if (header.startsWith(BEARER)) findDevice(hashDeviceKey(header.removePrefix(BEARER))) else null

private suspend fun ApplicationCall.respondError(
    status: HttpStatusCode,
    reason: SyncError.Reason,
) = respondText(encodeMessage(SyncError.serializer(), SyncError(reason)), ContentType.Application.Json, status)
