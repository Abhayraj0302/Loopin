package com.example.loopin.data.local

data class NotificationSettings(
    val pushEnabled: Boolean = true,
    val messagePreviewEnabled: Boolean = true,
    val soundEnabled: Boolean = true
)
