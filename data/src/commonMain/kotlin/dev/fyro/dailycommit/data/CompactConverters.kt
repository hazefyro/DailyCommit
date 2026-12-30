package dev.fyro.dailycommit.data

import androidx.room3.ColumnTypeConverter
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

/** Stores ids as 16 bytes and dates as days since 1970. Both sort in the same order as their text. */
internal object CompactConverters {
    @ColumnTypeConverter
    fun toBytes(id: Uuid): ByteArray = id.toByteArray()

    @ColumnTypeConverter
    fun toUuid(bytes: ByteArray): Uuid = Uuid.fromByteArray(bytes)

    @ColumnTypeConverter
    fun toEpochDays(date: LocalDate): Long = date.toEpochDays()

    @ColumnTypeConverter
    fun toDate(epochDays: Long): LocalDate = LocalDate.fromEpochDays(epochDays)
}
