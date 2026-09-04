package com.example.loopin.presentation.auth.signup

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SignupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: SignupEvent) {
        when (event) {
            is SignupEvent.NameChanged -> {
                _uiState.value = _uiState.value.copy(name = event.name, nameError = null)
            }

            is SignupEvent.EmailChanged -> {
                _uiState.value = _uiState.value.copy(email = event.email, emailError = null)
            }

            is SignupEvent.PasswordChange -> {
                _uiState.value =
                    _uiState.value.copy(password = event.password, passwordError = null)
            }

            is SignupEvent.ConfirmPasswordChange -> {
                _uiState.value =
                    _uiState.value.copy(confirmPassword = event.confirmPassword, confirmPasswordError = null)
            }

            is SignupEvent.TogglePasswordVisiblity -> {
                _uiState.value =
                    _uiState.value.copy(isPasswordVisible = !_uiState.value.isPasswordVisible)
            }

            is SignupEvent.SignupClicked -> signup()
            is SignupEvent.SigninClicked -> {}
        }
    }

    private fun signup() {
        val name = _uiState.value.name.trim()
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        val confirmPassword = _uiState.value.confirmPassword

        var nameError: String? = null
        var emailError: String? = null
        var passwordError: String? = null
        var confirmPasswordError: String? = null

        if (name.isBlank()) {
            nameError = "Name cannot be empty"
        }

        if (email.isBlank()) {
            emailError = "Email cannot be empty"
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError = "Invalid email format"
        }

        if (password.isBlank()) {
            passwordError = "Password cannot be empty"
        } else if (password.length < 6) {
            passwordError = "Password must be at least 6 characters"
        }

        if (confirmPassword.isBlank()) {
            confirmPasswordError = "Please confirm your password"
        } else if (confirmPassword != password) {
            confirmPasswordError = "Passwords do not match"
        }

        if (nameError != null || emailError != null || passwordError != null || confirmPasswordError != null) {
            _uiState.value = _uiState.value.copy(
                nameError = nameError,
                emailError = emailError,
                passwordError = passwordError,
                confirmPasswordError = confirmPasswordError
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                nameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null
            )
            when (val result = authRepository.signupWithEmail(email, password, name)) {
                is Result.Success<*> -> {
                    val currentUser = authRepository.getCurrentUser()
                    if (currentUser != null) {
                        userRepository.createOrUpdateUserProfile(
                            User(
                                uid = currentUser.uid,
                                name = name,
                                email = email.trim().lowercase()
                            )
                        )
                    }
                    _uiState.value =
                        _uiState.value.copy(isLoading = false, isSignUpSuccessful = true)
                }

                is Result.Error -> {
                    val message = result.exception.message ?: "Sign up failed"
                    val lowerMsg = message.lowercase()
                    if (lowerMsg.contains("configuration_not_found")) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            emailError = "Email/Password sign-in is disabled in Firebase Console."
                        )
                    } else if (lowerMsg.contains("password")) {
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
