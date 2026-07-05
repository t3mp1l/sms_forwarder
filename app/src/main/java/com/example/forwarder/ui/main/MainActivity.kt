package com.example.forwarder.ui.main

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.forwarder.R
import com.example.forwarder.databinding.ActivityMainBinding
import com.example.forwarder.service.ForwarderForegroundService
import com.example.forwarder.ui.log.EventLogAdapter
import com.example.forwarder.ui.settings.SettingsActivity
import com.example.forwarder.util.PermissionHelper
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private val logAdapter = EventLogAdapter()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (!allGranted) {
            Snackbar.make(
                binding.root,
                getString(R.string.permissions_required_message),
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        setupRecyclerView()
        setupButtons()
        observeViewModel()
        requestPermissionsIfNeeded()
        checkNotificationListenerAccess()
    }

    override fun onResume() {
        super.onResume()
        // Re-check notification listener in case user just granted it in Settings
        updateNotificationListenerBadge()
    }

    // ── UI setup ──────────────────────────────────────────────────────────────

    private fun setupRecyclerView() {
        binding.rvEventLog.apply {
            adapter = logAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun setupButtons() {
        binding.btnStartService.setOnClickListener {
            ForwarderForegroundService.start(this)
            binding.btnStartService.isEnabled = false
            binding.btnStopService.isEnabled = true
        }

        binding.btnStopService.setOnClickListener {
            ForwarderForegroundService.stop(this)
            binding.btnStartService.isEnabled = true
            binding.btnStopService.isEnabled = false
        }

        binding.btnNotificationAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.webhookUrl.collect { url ->
                        binding.tvWebhookUrl.text = if (url.isBlank())
                            getString(R.string.webhook_not_configured)
                        else url
                    }
                }
                launch {
                    viewModel.smsEnabled.collect { enabled ->
                        binding.tvSmsStatus.text = getString(
                            if (enabled) R.string.status_enabled else R.string.status_disabled
                        )
                    }
                }
                launch {
                    viewModel.notifEnabled.collect { enabled ->
                        binding.tvNotifStatus.text = getString(
                            if (enabled) R.string.status_enabled else R.string.status_disabled
                        )
                    }
                }
                launch {
                    viewModel.pendingCount.collect { count ->
                        binding.tvPendingCount.text =
                            getString(R.string.pending_count, count)
                    }
                }
                launch {
                    viewModel.recentEvents.collect { events ->
                        logAdapter.submitList(events)
                    }
                }
            }
        }
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    private fun requestPermissionsIfNeeded() {
        val perms = PermissionHelper.runtimePermissions.filter { perm ->
            !PermissionHelper.hasSmsPermission(this) || perm != android.Manifest.permission.RECEIVE_SMS
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(PermissionHelper.runtimePermissions)
        }
    }

    private fun checkNotificationListenerAccess() {
        if (!PermissionHelper.hasNotificationListenerAccess(this)) {
            binding.cardNotificationAccess.visibility = android.view.View.VISIBLE
        } else {
            binding.cardNotificationAccess.visibility = android.view.View.GONE
        }
    }

    private fun updateNotificationListenerBadge() {
        val hasAccess = PermissionHelper.hasNotificationListenerAccess(this)
        binding.cardNotificationAccess.visibility =
            if (hasAccess) android.view.View.GONE else android.view.View.VISIBLE
    }

    // ── Menu ──────────────────────────────────────────────────────────────────

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
