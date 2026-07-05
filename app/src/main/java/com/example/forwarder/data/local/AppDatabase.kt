package com.example.forwarder.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@TypeConverters(AppDatabase.Converters::class)
@Database(
    entities = [EventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao

    class Converters {
        @TypeConverter
        fun fromEventType(value: com.example.forwarder.data.model.EventType): String = value.name

        @TypeConverter
        fun toEventType(value: String): com.example.forwarder.data.model.EventType =
            com.example.forwarder.data.model.EventType.valueOf(value)

        @TypeConverter
        fun fromDeliveryStatus(value: DeliveryStatus): String = value.name

        @TypeConverter
        fun toDeliveryStatus(value: String): DeliveryStatus = DeliveryStatus.valueOf(value)
    }
}
