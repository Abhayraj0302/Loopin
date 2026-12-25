package com.example.loopin.presentation.profile.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.data.local.NotificationPreferences
import com.example.loopin.data.local.NotificationSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationPreferences: NotificationPreferences,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    val settings: StateFlow<NotificationSettings> = notificationPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationSettings())

    fun setPushEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setPushEnabled(enabled) }
    }

    fun setMessagePreviewEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setMessagePreviewEnabled(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationPreferences.setSoundEnabled(enabled) }
    }
}