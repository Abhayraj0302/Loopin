package com.example.loopin.presentation.auth.signup

import com.example.loopin.core.util.UsernameRules
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class SignupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState = _uiState.asStateFlow()

    private var checkUsernameJob: Job? = null

    fun onEvent(event: SignupEvent) {
        when (event) {
            is SignupEvent.NameChanged -> {
                _uiState.value = _uiState.value.copy(name = event.name, nameError = null)
            }

            is SignupEvent.UsernameChanged -> {
                onUsernameChanged(event.username)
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

    private fun onUsernameChanged(username: String) {
        checkUsernameJob?.cancel()
        val trimmed = username.trim()
        val lower = trimmed.lowercase()

        _uiState.value = _uiState.value.copy(
            username = username,
            usernameError = null,
            isUsernameAvailable = null,
            isCheckingUsername = false
        )

        if (trimmed.isBlank()) {
            return
        }

        if (!UsernameRules.isValid(lower)) {
            _uiState.value = _uiState.value.copy(
                usernameError = UsernameRules.FORMAT_HINT,
                isUsernameAvailable = false
            )
            return
        }

        checkUsernameJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCheckingUsername = true, usernameError = null)
            delay(400)
            when (val result = userRepository.isUsernameAvailable(lower)) {
                is Result.Success -> {
                    val available = result.data
                    _uiState.value = _uiState.value.copy(
                        isCheckingUsername = false,
                        isUsernameAvailable = available,
                        usernameError = if (available) null else "Username already taken"
                    )
                }

                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isCheckingUsername = false,
                        isUsernameAvailable = false,
                        usernameError = result.exception.message ?: "Failed to check username"
                    )
                }

                else -> {
                    _uiState.value = _uiState.value.copy(isCheckingUsername = false)
                }
            }
        }
    }

    private fun signup() {
        if (_uiState.value.isLoading) return
        val name = _uiState.value.name.trim()
        val username = _uiState.value.username.trim()
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        val confirmPassword = _uiState.value.confirmPassword

        var nameError: String? = null
        var usernameError: String? = null
        var emailError: String? = null
        var passwordError: String? = null
        var confirmPasswordError: String? = null

        if (name.isBlank()) {
            nameError = "Name cannot be empty"
        }

        if (username.isBlank()) {
            usernameError = "Username cannot be empty"
        } else if (!UsernameRules.isValid(username)) {
            usernameError = UsernameRules.FORMAT_HINT
        } else if (_uiState.value.isUsernameAvailable != true) {
            usernameError = _uiState.value.usernameError ?: "Username is not available"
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

        if (nameError != null || usernameError != null || emailError != null || passwordError != null || confirmPasswordError != null) {
            _uiState.value = _uiState.value.copy(
                nameError = nameError,
                usernameError = usernameError,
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
                usernameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null
            )
            when (val result = authRepository.signupWithEmail(email, password, name)) {
                is Result.Success<*> -> {
                    val currentUser = authRepository.getCurrentUser()
                    if (currentUser != null) {
                        // The username is written together with its reservation, so two
                        // people can never end up with the same handle.
                        val profileResult = userRepository.createOrUpdateUserProfile(
                            User(uid = currentUser.uid, name = name, createdAt = currentUser.createdAt)
                        )
                        val setupResult = if (profileResult is Result.Error) {
                            profileResult
                        } else {
                            userRepository.reserveUsername(currentUser.uid, username)
                        }
                        if (setupResult is Result.Error) {
                            // Roll back so a half-created account isn't left behind.
                            userRepository.deleteUserProfile(currentUser.uid)
                            authRepository.deleteCurrentUser()
                            val taken = setupResult.exception.message
                                ?.contains("taken", ignoreCase = true) == true
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                isSignUpSuccessful = false,
                                usernameError = if (taken) "That username was just taken — try another" else null,
                                isUsernameAvailable = if (taken) false else _uiState.value.isUsernameAvailable,
                                emailError = if (taken) null else "Couldn't finish creating your account. Please try again."
                            )
                            return@launch
                        }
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
