package com.example.forwarder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.service.ForwarderForegroundService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var prefsManager: PrefsManager

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED
            )
        ) return

        // Only restart if the user had at least one forwarding feature enabled
        if (prefsManager.smsForwardingEnabled.value ||
            prefsManager.notificationForwardingEnabled.value
        ) {
            ForwarderForegroundService.start(context)
        }
    }
}
