package com.example.loopin.presentation.auth.usernamesetup

sealed class UsernameSetupEvent {
    data class UsernameChanged(val username: String) : UsernameSetupEvent()
    data object SaveClicked : UsernameSetupEvent()
}
