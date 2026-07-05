package com.example.forwarder.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrefsManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("forwarder_prefs", Context.MODE_PRIVATE)

    // ── Webhook ──────────────────────────────────────────────────────────────

    private val _webhookUrl = MutableStateFlow(prefs.getString(KEY_WEBHOOK_URL, "") ?: "")
    val webhookUrl: StateFlow<String> = _webhookUrl

    fun setWebhookUrl(url: String) {
        prefs.edit { putString(KEY_WEBHOOK_URL, url) }
        _webhookUrl.value = url
    }

    // ── Device identifier ────────────────────────────────────────────────────

    val deviceId: String
        get() = prefs.getString(KEY_DEVICE_ID, "device-1") ?: "device-1"

    fun setDeviceId(id: String) = prefs.edit { putString(KEY_DEVICE_ID, id) }

    // ── Feature toggles ──────────────────────────────────────────────────────

    private val _smsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SMS_ENABLED, false))
    val smsForwardingEnabled: StateFlow<Boolean> = _smsEnabled

    fun setSmsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SMS_ENABLED, enabled) }
        _smsEnabled.value = enabled
    }

    private val _notifEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIF_ENABLED, false))
    val notificationForwardingEnabled: StateFlow<Boolean> = _notifEnabled

    fun setNotificationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIF_ENABLED, enabled) }
        _notifEnabled.value = enabled
    }

    // ── Network constraints ──────────────────────────────────────────────────

    val forwardOnlyWifi: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY, false)

    fun setForwardOnlyWifi(wifiOnly: Boolean) = prefs.edit { putBoolean(KEY_WIFI_ONLY, wifiOnly) }

    // ── Notification filter ──────────────────────────────────────────────────

    private val _allowedPackages = MutableStateFlow(
        prefs.getStringSet(KEY_ALLOWED_PACKAGES, emptySet()) ?: emptySet()
    )
    val allowedPackages: StateFlow<Set<String>> = _allowedPackages

    fun setAllowedPackages(packages: Set<String>) {
        prefs.edit { putStringSet(KEY_ALLOWED_PACKAGES, packages) }
        _allowedPackages.value = packages
    }

    // ── Retry configuration ──────────────────────────────────────────────────

    val maxRetries: Int
        get() = prefs.getInt(KEY_MAX_RETRIES, 3)

    fun setMaxRetries(retries: Int) = prefs.edit { putInt(KEY_MAX_RETRIES, retries) }

    // ── Service state ────────────────────────────────────────────────────────

    var serviceRunning: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_RUNNING, false)
        set(value) = prefs.edit { putBoolean(KEY_SERVICE_RUNNING, value) }

    companion object {
        private const val KEY_WEBHOOK_URL = "webhook_url"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_SMS_ENABLED = "sms_enabled"
        private const val KEY_NOTIF_ENABLED = "notification_enabled"
        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_ALLOWED_PACKAGES = "allowed_packages"
        private const val KEY_MAX_RETRIES = "max_retries"
        private const val KEY_SERVICE_RUNNING = "service_running"
    }
}
