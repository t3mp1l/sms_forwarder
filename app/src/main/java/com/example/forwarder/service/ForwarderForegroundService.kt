package com.example.forwarder.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.data.repository.ForwardRepository
import com.example.forwarder.network.DeliveryResult
import com.example.forwarder.network.WebhookClient
import com.example.forwarder.util.Extensions
import com.example.forwarder.util.NotificationHelper
import com.example.forwarder.util.toWebhookPayload
import com.example.forwarder.worker.RetryWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ForwarderForegroundService : LifecycleService() {

    @Inject lateinit var repository: ForwardRepository
    @Inject lateinit var webhookClient: WebhookClient
    @Inject lateinit var prefsManager: PrefsManager
    @Inject lateinit var notificationHelper: NotificationHelper

    // Unlimited buffer — Room is the actual persistence layer; this is just a dispatch queue
    private val eventChannel = Channel<ForwardEvent>(Channel.UNLIMITED)

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIF_ID, notificationHelper.buildServiceNotification())
        prefsManager.serviceRunning = true
        launchEventProcessor()
        replayPendingFromDb()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY   // restart automatically if killed by OS
    }

    override fun onDestroy() {
        super.onDestroy()
        prefsManager.serviceRunning = false
        eventChannel.close()
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /** Called from SmsReceiver and AppNotificationListenerService. */
    fun enqueueEvent(event: ForwardEvent) {
        eventChannel.trySend(event)
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private fun launchEventProcessor() {
        lifecycleScope.launch {
            for (event in eventChannel) {
                deliverWithFallback(event)
            }
        }
    }

    /** On startup, pick up any events that were persisted but never delivered. */
    private fun replayPendingFromDb() {
        lifecycleScope.launch {
            repository.getPendingEvents().forEach { entity ->
                eventChannel.trySend(entity.toForwardEvent())
            }
        }
    }

    private suspend fun deliverWithFallback(event: ForwardEvent) {
        val url = prefsManager.webhookUrl.value
        if (url.isBlank()) {
            repository.markFailed(event.id, "No webhook URL configured")
            return
        }

        val payload = event.toWebhookPayload()

        when (val result = webhookClient.post(url, payload)) {
            is DeliveryResult.Success -> {
                repository.markDelivered(event.id)
            }
            is DeliveryResult.NetworkError,
            is DeliveryResult.ServerError -> {
                repository.markRetrying(event.id)
                RetryWorker.schedule(applicationContext, event.id)
            }
            is DeliveryResult.ClientError -> {
                // 4xx = permanent failure (misconfigured URL, auth error, etc.) — do not retry
                repository.markFailed(event.id, result.message)
                notificationHelper.showDeliveryFailureAlert(event, result.message)
            }
        }
    }

    private fun com.example.forwarder.data.local.EventEntity.toForwardEvent() =
        com.example.forwarder.data.model.ForwardEvent(
            id = id, type = type, source = source, title = title, body = body,
            timestampMs = timestampMs, deviceId = deviceId, appVersion = appVersion
        )

    // ── Static helpers ────────────────────────────────────────────────────────

    companion object {
        const val NOTIF_ID = 1001

        // Singleton reference so receivers can call enqueueEvent() directly
        @Volatile
        private var instance: ForwarderForegroundService? = null

        fun getInstance(): ForwarderForegroundService? = instance

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ForwarderForegroundService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ForwarderForegroundService::class.java))
        }
    }

    init {
        instance = this
    }
}
