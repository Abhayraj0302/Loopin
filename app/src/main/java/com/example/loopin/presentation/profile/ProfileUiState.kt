package com.example.loopin.presentation.profile

import com.example.loopin.domain.model.User

data class ProfileUiState(
    val user: User? = null,
    val isLoggingOut: Boolean = false,
    val loggedOut: Boolean = false,
    val showLogoutConfirm: Boolean = false
)