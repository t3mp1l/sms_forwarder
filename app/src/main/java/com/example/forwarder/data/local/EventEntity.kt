package com.example.forwarder.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.forwarder.data.model.EventType

enum class DeliveryStatus {
    PENDING,
    DELIVERED,
    RETRYING,
    FAILED
}

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val type: EventType,
    val source: String,
    val title: String?,
    val body: String,
    val timestampMs: Long,
    val deviceId: String,
    val appVersion: String,
    val status: DeliveryStatus = DeliveryStatus.PENDING,
    val retryCount: Int = 0,
    val lastAttemptMs: Long = 0L,
    val errorMessage: String? = null
)
