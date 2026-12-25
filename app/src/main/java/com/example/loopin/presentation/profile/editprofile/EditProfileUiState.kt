package com.example.loopin.presentation.profile.editprofile

data class EditProfileUiState(
    val name: String = "",
    val username: String = "",
    val initialUsername: String = "",
    val email: String = "",
    val uid: String = "",
    val about: String = "",
    val initialAbout: String = "",
    /** Changes whenever the photo does; 0 means there is no photo. */
    val photoVersion: Long = 0L,
    val isSavingPhoto: Boolean = false,
    val nameError: String? = null,
    val usernameError: String? = null,
    val isCheckingUsername: Boolean = false,
    val isUsernameAvailable: Boolean? = null,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)