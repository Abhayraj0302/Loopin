package com.example.loopin.presentation.profile.editprofile

sealed class EditProfileEvent {
    data class NameChanged(val name: String) : EditProfileEvent()
    object SaveClicked : EditProfileEvent()
}