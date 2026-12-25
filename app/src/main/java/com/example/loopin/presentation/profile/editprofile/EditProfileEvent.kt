package com.example.loopin.presentation.profile.editprofile

sealed class EditProfileEvent {
    data class NameChanged(val name: String) : EditProfileEvent()
    data class UsernameChanged(val username: String) : EditProfileEvent()
    data class AboutChanged(val about: String) : EditProfileEvent()
    data class PhotoPicked(val uri: android.net.Uri) : EditProfileEvent()
    object RemovePhotoClicked : EditProfileEvent()
    object SaveClicked : EditProfileEvent()
}