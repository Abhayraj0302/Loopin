package com.example.loopin.presentation.profile.editprofile

data class EditProfileUiState(
    val name: String = "",
    val username: String = "",
    val initialUsername: String = "",
    val email: String = "",
    val nameError: String? = null,
    val usernameError: String? = null,
    val isCheckingUsername: Boolean = false,
    val isUsernameAvailable: Boolean? = null,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)