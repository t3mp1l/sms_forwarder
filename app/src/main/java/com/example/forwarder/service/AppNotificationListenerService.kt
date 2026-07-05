package com.example.forwarder.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.forwarder.BuildConfig
import com.example.forwarder.data.model.EventType
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.data.repository.ForwardRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AppNotificationListenerService : NotificationListenerService() {

    @Inject lateinit var prefsManager: PrefsManager
    @Inject lateinit var repository: ForwardRepository

    // Scope tied to the service; cancelled in onDestroy
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!prefsManager.notificationForwardingEnabled.value) return

        // Never forward our own notifications — avoids feedback loops
        if (sbn.packageName == packageName) return

        // Package filter: if configured, only forward allowed packages
        val allowed = prefsManager.allowedPackages.value
        if (allowed.isNotEmpty() && sbn.packageName !in allowed) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
        )?.toString()

        // Skip notifications with no readable body — likely system/silent notifications
        if (body.isNullOrBlank()) return

        val event = ForwardEvent(
            type = EventType.NOTIFICATION,
            source = sbn.packageName,
            title = title,
            body = body,
            deviceId = prefsManager.deviceId,
            appVersion = BuildConfig.VERSION_NAME
        )

        scope.launch {
            repository.enqueueEvent(event)
            // If the foreground service is running, hand it off immediately
            ForwarderForegroundService.getInstance()?.enqueueEvent(event)
                ?: ForwarderForegroundService.start(applicationContext)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
