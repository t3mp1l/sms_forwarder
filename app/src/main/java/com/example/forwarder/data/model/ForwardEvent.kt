package com.example.forwarder.data.model

import java.util.UUID

data class ForwardEvent(
    val id: String = UUID.randomUUID().toString(),
    val type: EventType,
    val source: String,      // phone number for SMS, package name for notifications
    val title: String?,      // null for SMS
    val body: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val deviceId: String,
    val appVersion: String
)
