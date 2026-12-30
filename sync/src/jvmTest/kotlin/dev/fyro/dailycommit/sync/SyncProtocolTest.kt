package dev.fyro.dailycommit.sync

import dev.fyro.dailycommit.backup.HabitData
import dev.fyro.dailycommit.model.Fixed
import dev.fyro.dailycommit.model.Habit
import dev.fyro.dailycommit.model.HabitCompletion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SyncProtocolTest {
    private val time = Instant.parse("2026-12-20T08:00:00.123456789Z")
    private val id = Uuid.parse("0193d0e4-7c2a-7b3c-8f12-3a4b5c6d7e8f")
    private val changes =
        HabitData(
            habits = listOf(Habit(id = id, name = "Run", createdAt = time)),
            completions =
                listOf(
                    HabitCompletion(
                        id = id,
                        habitId = id,
                        value = Fixed.ONE,
                        date = LocalDate(2026, 12, 20),
                        createdAt = time,
                    ),
                ),
        )
    private val changesText =
        """{"habits":[{"id":"$id","name":"Run","type":"BOOLEAN","targetRaw":100,"unit":null,""" +
            """"frequency":{"type":"daily"},"description":null,"icon":"TERMINAL","color":"EMERALD",""" +
            """"reminderTime":null,"sortOrder":0,"createdAt":"$time","updatedAt":"$time","archivedAt":null,""" +
            """"deletedAt":null}],"completions":[{"id":"$id","habitId":"$id","valueRaw":100,"date":"2026-12-20",""" +
            """"note":null,"createdAt":"$time","updatedAt":"$time","deletedAt":null}]}"""

    /** If one of these texts has to change, raise [SYNC_PROTOCOL_VERSION]: older apps cannot read it. */
    @Test
    fun messagesKeepTheirForm() {
        assertEquals(1, SYNC_PROTOCOL_VERSION)
        val request = SyncRequest(checkpoint = null, receivedRevision = 7, changes = changes)
        val requestText = """{"checkpoint":null,"receivedRevision":7,"changes":$changesText}"""
        assertEquals(requestText, encodeMessage(SyncRequest.serializer(), request))
        assertEquals(request, decodeRequest(requestText))

        val response = SyncResponse(checkpoint = id, lastRevision = 9, hasMore = true, changes = changes)
        val responseText = """{"checkpoint":"$id","lastRevision":9,"hasMore":true,"changes":$changesText}"""
        assertEquals(responseText, encodeMessage(SyncResponse.serializer(), response))
        assertEquals(response, decodeResponse(responseText))
    }
}
