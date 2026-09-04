package com.example.loopin.presentation.auth.login

sealed class LoginEvent{
    data class EmailChanged(val email : String)  : LoginEvent()
    data class PasswordChange(val password : String)  : LoginEvent()
    data object TogglePasswordVisiblity  : LoginEvent()
    data object LoginClicked  : LoginEvent()
    data object ForgotPasswordClicked  : LoginEvent()
    data class ResetEmailChanged(val email : String)  : LoginEvent()
    data object SendResetClicked  : LoginEvent()
    data object DismissForgotPasswordDialog  : LoginEvent()
    data object SignUpClicked  : LoginEvent()
}