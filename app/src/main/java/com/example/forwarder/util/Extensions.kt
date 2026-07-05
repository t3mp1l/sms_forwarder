package com.example.forwarder.util

import com.example.forwarder.data.local.DeliveryStatus
import com.example.forwarder.data.local.EventEntity
import com.example.forwarder.data.model.EventType
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.data.model.WebhookPayload
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

fun ForwardEvent.toEntity(status: DeliveryStatus = DeliveryStatus.PENDING): EventEntity =
    EventEntity(
        id = id,
        type = type,
        source = source,
        title = title,
        body = body,
        timestampMs = timestampMs,
        deviceId = deviceId,
        appVersion = appVersion,
        status = status
    )

fun ForwardEvent.toWebhookPayload(): WebhookPayload =
    WebhookPayload(
        eventId = id,
        eventType = type.name.lowercase(),
        source = source,
        title = title,
        body = body,
        timestampMs = timestampMs,
        timestampIso = Instant.ofEpochMilli(timestampMs)
            .atOffset(ZoneOffset.UTC)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        deviceId = deviceId,
        appVersion = appVersion
    )

fun EventEntity.toWebhookPayload(): WebhookPayload =
    WebhookPayload(
        eventId = id,
        eventType = type.name.lowercase(),
        source = source,
        title = title,
        body = body,
        timestampMs = timestampMs,
        timestampIso = Instant.ofEpochMilli(timestampMs)
            .atOffset(ZoneOffset.UTC)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        deviceId = deviceId,
        appVersion = appVersion
    )

fun EventEntity.toForwardEvent(): ForwardEvent =
    ForwardEvent(
        id = id,
        type = type,
        source = source,
        title = title,
        body = body,
        timestampMs = timestampMs,
        deviceId = deviceId,
        appVersion = appVersion
    )
