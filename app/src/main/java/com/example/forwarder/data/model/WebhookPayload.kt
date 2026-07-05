package com.example.forwarder.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WebhookPayload(
    @Json(name = "event_id") val eventId: String,
    @Json(name = "event_type") val eventType: String,   // "sms" | "notification"
    val source: String,
    val title: String?,
    val body: String,
    @Json(name = "timestamp_ms") val timestampMs: Long,
    @Json(name = "timestamp_iso") val timestampIso: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "app_version") val appVersion: String
)
