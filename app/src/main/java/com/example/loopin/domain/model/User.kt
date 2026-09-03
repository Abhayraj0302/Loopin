package com.example.loopin.domain.model

data class User(
    val uid : String = "",
    val name : String = "",
    val email : String = "",
    val isOnline : Boolean = false,
    val lastSeen : Long = 0L,
    val fcmToken : String ?= null
)
