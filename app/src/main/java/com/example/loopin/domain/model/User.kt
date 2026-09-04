package com.example.loopin.domain.model

import com.google.firebase.firestore.PropertyName

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val username: String = "",
    @get:PropertyName("isOnline")
    @field:PropertyName("isOnline")
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val fcmToken: String? = null
)
