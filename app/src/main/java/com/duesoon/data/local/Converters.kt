package com.duesoon.data.local

import androidx.room.TypeConverter
import java.time.Instant

/** TypeConverter cho Room: lưu [Instant] dạng epoch millis, [SyncState] dạng tên enum. */
class Converters {
    @TypeConverter
    fun instantToLong(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun longToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun syncStateToString(value: SyncState): String = value.name

    @TypeConverter
    fun stringToSyncState(value: String): SyncState = SyncState.valueOf(value)
}
