package com.example.loopin.presentation.profile.editprofile

data class EditProfileUiState(
    val name: String = "",
    val email: String = "",
    val nameError: String? = null,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)