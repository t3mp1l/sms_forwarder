package com.example.forwarder.ui.settings

import android.os.Bundle
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import com.example.forwarder.R
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.service.ForwarderForegroundService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : PreferenceFragmentCompat() {

    @Inject lateinit var prefsManager: PrefsManager

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        bindPreferences()
    }

    private fun bindPreferences() {
        // Webhook URL
        findPreference<EditTextPreference>(KEY_WEBHOOK_URL)?.apply {
            text = prefsManager.webhookUrl.value
            setOnPreferenceChangeListener { _, newValue ->
                prefsManager.setWebhookUrl(newValue as String)
                true
            }
        }

        // Device ID
        findPreference<EditTextPreference>(KEY_DEVICE_ID)?.apply {
            text = prefsManager.deviceId
            setOnPreferenceChangeListener { _, newValue ->
                prefsManager.setDeviceId(newValue as String)
                true
            }
        }

        // SMS forwarding toggle
        findPreference<SwitchPreferenceCompat>(KEY_SMS_ENABLED)?.apply {
            isChecked = prefsManager.smsForwardingEnabled.value
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as Boolean
                prefsManager.setSmsEnabled(enabled)
                updateServiceState()
                true
            }
        }

        // Notification forwarding toggle
        findPreference<SwitchPreferenceCompat>(KEY_NOTIF_ENABLED)?.apply {
            isChecked = prefsManager.notificationForwardingEnabled.value
            setOnPreferenceChangeListener { _, newValue ->
                val enabled = newValue as Boolean
                prefsManager.setNotificationEnabled(enabled)
                updateServiceState()
                true
            }
        }

        // Wi-Fi only
        findPreference<SwitchPreferenceCompat>(KEY_WIFI_ONLY)?.apply {
            isChecked = prefsManager.forwardOnlyWifi
            setOnPreferenceChangeListener { _, newValue ->
                prefsManager.setForwardOnlyWifi(newValue as Boolean)
                true
            }
        }

        // Allowed packages
        findPreference<EditTextPreference>(KEY_ALLOWED_PACKAGES)?.apply {
            text = prefsManager.allowedPackages.value.joinToString(",")
            setOnPreferenceChangeListener { _, newValue ->
                val packages = (newValue as String)
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
                prefsManager.setAllowedPackages(packages)
                true
            }
        }

        // Max retries
        findPreference<SeekBarPreference>(KEY_MAX_RETRIES)?.apply {
            value = prefsManager.maxRetries
            setOnPreferenceChangeListener { _, newValue ->
                prefsManager.setMaxRetries(newValue as Int)
                true
            }
        }
    }

    /** Start or stop the service based on current feature toggle state. */
    private fun updateServiceState() {
        val ctx = requireContext()
        if (prefsManager.smsForwardingEnabled.value ||
            prefsManager.notificationForwardingEnabled.value
        ) {
            ForwarderForegroundService.start(ctx)
        } else {
            ForwarderForegroundService.stop(ctx)
        }
    }

    companion object {
        const val KEY_WEBHOOK_URL = "webhook_url"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_SMS_ENABLED = "sms_enabled"
        const val KEY_NOTIF_ENABLED = "notification_enabled"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_ALLOWED_PACKAGES = "allowed_packages"
        const val KEY_MAX_RETRIES = "max_retries"
    }
}
