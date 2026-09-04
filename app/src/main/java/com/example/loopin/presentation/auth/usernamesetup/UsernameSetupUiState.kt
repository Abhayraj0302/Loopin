package com.example.loopin.presentation.auth.usernamesetup

data class UsernameSetupUiState(
    val username: String = "",
    val usernameError: String? = null,
    val isCheckingUsername: Boolean = false,
    val isUsernameAvailable: Boolean? = null,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false
)
