package com.example.loopin.presentation.auth.signup

sealed class SignupEvent {
    data class NameChanged(val name: String) : SignupEvent()
    data class UsernameChanged(val username: String) : SignupEvent()
    data class EmailChanged(val email: String) : SignupEvent()
    data class PasswordChange(val password: String) : SignupEvent()
    data class ConfirmPasswordChange(val confirmPassword: String) : SignupEvent()
    data object TogglePasswordVisiblity : SignupEvent()
    data object SignupClicked : SignupEvent()
    data object SigninClicked : SignupEvent()
}
