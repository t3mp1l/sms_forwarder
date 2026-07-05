package com.example.forwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.forwarder.BuildConfig
import com.example.forwarder.data.model.EventType
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.data.repository.ForwardRepository
import com.example.forwarder.service.ForwarderForegroundService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject lateinit var prefsManager: PrefsManager
    @Inject lateinit var repository: ForwardRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!prefsManager.smsForwardingEnabled.value) return

        // Parse all PDUs from the intent
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            ?: return

        // Group multi-part SMS by originating address and concatenate in order
        val grouped = messages.groupBy { it.originatingAddress ?: "unknown" }

        // goAsync() extends receiver lifetime to ~60 s so the coroutine can finish
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                grouped.forEach { (address, parts) ->
                    val body = parts.joinToString("") { it.messageBody ?: "" }
                    if (body.isBlank()) return@forEach

                    val event = ForwardEvent(
                        type = EventType.SMS,
                        source = address,
                        title = null,
                        body = body,
                        deviceId = prefsManager.deviceId,
                        appVersion = BuildConfig.VERSION_NAME
                    )

                    // Persist first — guarantees no data loss even if service is down
                    repository.enqueueEvent(event)

                    // Hand to the running service for immediate delivery
                    val service = ForwarderForegroundService.getInstance()
                    if (service != null) {
                        service.enqueueEvent(event)
                    } else {
                        // Service not running; start it — it will replay pending from DB
                        ForwarderForegroundService.start(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
