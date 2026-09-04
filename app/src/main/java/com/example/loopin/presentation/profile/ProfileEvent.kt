package com.example.loopin.presentation.profile

sealed class ProfileEvent {
    object LogoutClicked : ProfileEvent()
    object LogoutConfirmed : ProfileEvent()
    object LogoutDismissed : ProfileEvent()
}