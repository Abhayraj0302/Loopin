package com.example.loopin.presentation.auth.login

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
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
            is LoginEvent.ForgotPasswordClicked -> {}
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

        if (emailError != null || passwordError != null) {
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
                is Result.Success<*> ->
                    _uiState.value = _uiState.value.copy(isLoading = false, isLoginSuccessful = true)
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
}
