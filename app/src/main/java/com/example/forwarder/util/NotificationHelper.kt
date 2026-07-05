package com.example.forwarder.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.forwarder.R
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.ui.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun createChannels() {
        val mgr = context.getSystemService(NotificationManager::class.java)

        // Low importance — persistent service notification should be subtle
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SERVICE,
                "Forwarder Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the forwarder running in the background"
                setShowBadge(false)
            }
        )

        // Default importance — delivery failure alerts the user
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ERRORS,
                "Delivery Failures",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when a message could not be delivered to the webhook"
            }
        )
    }

    fun buildServiceNotification(): Notification {
        val tapIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setContentTitle("Forwarder Active")
            .setContentText("Monitoring SMS and notifications")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(tapIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun showDeliveryFailureAlert(event: ForwardEvent, reason: String) {
        val notifId = event.id.hashCode()
        val notification = NotificationCompat.Builder(context, CHANNEL_ERRORS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Delivery failed")
            .setContentText("${event.type.name} from ${event.source}: $reason")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Type: ${event.type.name}\nSource: ${event.source}\nReason: $reason")
            )
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted; silently skip
        }
    }

    companion object {
        const val CHANNEL_SERVICE = "forwarder_service"
        const val CHANNEL_ERRORS = "delivery_errors"
    }
}
