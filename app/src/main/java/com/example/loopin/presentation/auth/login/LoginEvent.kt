package com.example.loopin.presentation.auth.login

sealed class LoginEvent{
    data class EmailChanged(val email : String)  : LoginEvent()
    data class PasswordChange(val password : String)  : LoginEvent()
    data object TogglePasswordVisiblity  : LoginEvent()
    data object LoginClicked  : LoginEvent()
    data object ForgotPasswordClicked  : LoginEvent()
    data object SignUpClicked  : LoginEvent()
}