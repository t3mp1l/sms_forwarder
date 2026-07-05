package com.example.forwarder.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.forwarder.data.local.EventEntity
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.data.repository.ForwardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefs: PrefsManager,
    repository: ForwardRepository
) : ViewModel() {

    val webhookUrl: StateFlow<String> = prefs.webhookUrl
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val smsEnabled: StateFlow<Boolean> = prefs.smsForwardingEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val notifEnabled: StateFlow<Boolean> = prefs.notificationForwardingEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val pendingCount: StateFlow<Int> = repository.getPendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val recentEvents: StateFlow<List<EventEntity>> = repository.getRecentEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
