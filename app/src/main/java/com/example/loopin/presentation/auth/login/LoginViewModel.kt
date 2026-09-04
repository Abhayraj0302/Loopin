package com.example.loopin.presentation.auth.login

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
): ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.EmailChanged ->
                _uiState.value = _uiState.value.copy(email = event.email, emailError = null)

            is LoginEvent.PasswordChange ->
                _uiState.value = _uiState.value.copy(password = event.password, passwordError = null)

            is LoginEvent.TogglePasswordVisiblity ->
                _uiState.value =  _uiState.value.copy(isPasswordVisible = !_uiState.value.isPasswordVisible)

            is LoginEvent.LoginClicked -> login()
            is LoginEvent.ForgotPasswordClicked -> {
                _uiState.value = _uiState.value.copy(
                    showForgotPasswordDialog = true,
                    resetEmail = _uiState.value.email,
                    resetEmailError = null,
                    resetEmailSent = false
                )
            }
            is LoginEvent.DismissForgotPasswordDialog -> {
                _uiState.value = _uiState.value.copy(
                    showForgotPasswordDialog = false,
                    resetEmailError = null,
                    resetEmailSent = false
                )
            }
            is LoginEvent.ResetEmailChanged -> {
                _uiState.value = _uiState.value.copy(
                    resetEmail = event.email,
                    resetEmailError = null
                )
            }
            is LoginEvent.SendResetClicked -> sendResetEmail()
            is LoginEvent.SignUpClicked -> {} // navigate to Signup Screen
        }
    }

    private fun login() {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password.trim()

        var emailError: String? = null
        var passwordError: String? = null

        if (email.isBlank()) {
            emailError = "Email cannot be empty"
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError = "Invalid email format"
        }

        if (password.isBlank()) {
            passwordError = "Password cannot be empty"
        }

        if ((emailError != null) || (passwordError != null)) {
            _uiState.value = _uiState.value.copy(
                emailError = emailError,
                passwordError = passwordError
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                emailError = null,
                passwordError = null
            )
            when (val result = authRepository.login(email, password)) {
                is Result.Success<*> -> {
                    val currentUser = authRepository.getCurrentUser()
                    if (currentUser != null) {
                        userRepository.createOrUpdateUserProfile(currentUser)
                        val userProfile = userRepository.getUserById(currentUser.uid)
                        if (userProfile is Result.Success && userProfile.data?.username.isNullOrBlank()) {
                            _uiState.value = _uiState.value.copy(isLoading = false, needsUsernameSetup = true)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoading = false, isLoginSuccessful = true)
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(isLoading = false, isLoginSuccessful = true)
                    }
                }
                is Result.Error -> {
                    val message = result.exception.message ?: "Authentication failed"
                    val lowerMsg = message.lowercase()
                    if (lowerMsg.contains("configuration_not_found")) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            emailError = "Email/Password sign-in is disabled in Firebase Console."
                        )
                    } else if (lowerMsg.contains("password") || lowerMsg.contains("credential")) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            passwordError = message
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            emailError = message
                        )
                    }
                }
                else -> {}
            }
        }
    }

    private fun sendResetEmail() {
        val email = _uiState.value.resetEmail.trim()
        if (email.isBlank()) {
            _uiState.value = _uiState.value.copy(resetEmailError = "Email cannot be empty")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = _uiState.value.copy(resetEmailError = "Invalid email format")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                resetEmailError = null,
                resetEmailSent = false
            )
            when (val result = authRepository.sendPasswordResetEmail(email)) {
                is Result.Success<*> -> {
                    _uiState.value = _uiState.value.copy(
                        resetEmailSent = true,
                        resetEmailError = null
                    )
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        resetEmailSent = false,
                        resetEmailError = result.exception.message ?: "Failed to send reset email"
                    )
                }
                else -> {}
            }
        }
    }
}
