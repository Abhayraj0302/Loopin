package com.example.loopin.presentation.auth.usernamesetup

import com.example.loopin.core.util.UsernameRules
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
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
class UsernameSetupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsernameSetupUiState())
    val uiState = _uiState.asStateFlow()

    private var checkUsernameJob: Job? = null

    fun onEvent(event: UsernameSetupEvent) {
        when (event) {
            is UsernameSetupEvent.UsernameChanged -> onUsernameChanged(event.username)
            is UsernameSetupEvent.SaveClicked -> saveUsername()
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

        if (trimmed.isBlank()) return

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

    private fun saveUsername() {
        if (_uiState.value.isLoading) return
        val username = _uiState.value.username.trim()
        if (username.isBlank() || _uiState.value.isUsernameAvailable != true) {
            _uiState.value = _uiState.value.copy(
                usernameError = _uiState.value.usernameError ?: "Please enter a valid username"
            )
            return
        }

        val currentUser = authRepository.getCurrentUser() ?: return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, usernameError = null)
            when (val result = userRepository.reserveUsername(currentUser.uid, username)) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, isSaved = true)
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        usernameError = result.exception.message ?: "Failed to save username",
                        isUsernameAvailable = false
                    )
                }
                else -> {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }
}
