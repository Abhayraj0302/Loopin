package com.example.loopin.presentation.auth.login


data class LoginUiState(
    val email : String = "",
    val password : String = "",
    val isPasswordVisible : Boolean = false,
    val isLoading : Boolean = false,
    val emailError : String ?= null,
    val passwordError : String ?= null,
    val isLoginSuccessful : Boolean = false,
    val needsUsernameSetup : Boolean = false,
    val showForgotPasswordDialog : Boolean = false,
    val resetEmail : String = "",
    val resetEmailError : String ?= null,
    val resetEmailSent : Boolean = false,
    val isSendingReset : Boolean = false
)
