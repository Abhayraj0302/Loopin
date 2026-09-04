package com.example.loopin.presentation.profile.editprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

private val USERNAME_REGEX = "^[a-z0-9][a-z0-9._]{2,19}$".toRegex()

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState = _uiState.asStateFlow()

    private var checkUsernameJob: Job? = null

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        loadProfile()
    }

    private fun loadProfile() {
        val currentAuth = authRepository.getCurrentUser()
        _uiState.value = _uiState.value.copy(
            name = currentAuth?.name.orEmpty(),
            email = currentAuth?.email.orEmpty()
        )

        viewModelScope.launch {
            when (val result = userRepository.getUserById(currentUserId)) {
                is Result.Success -> {
                    val user = result.data
                    _uiState.value = _uiState.value.copy(
                        username = user?.username.orEmpty(),
                        initialUsername = user?.username.orEmpty()
                    )
                }
                else -> {}
            }
        }
    }

    fun onEvent(event: EditProfileEvent) {
        when (event) {
            is EditProfileEvent.NameChanged ->
                _uiState.value = _uiState.value.copy(name = event.name, nameError = null)

            is EditProfileEvent.UsernameChanged -> onUsernameChanged(event.username)

            is EditProfileEvent.SaveClicked -> save()
        }
    }

    private fun onUsernameChanged(username: String) {
        checkUsernameJob?.cancel()
        val trimmed = username.trim()
        val lower = trimmed.lowercase()

        _uiState.value = _uiState.value.copy(
            username = username,
            usernameError = null,
            isUsernameAvailable = if (lower == _uiState.value.initialUsername.lowercase()) null else _uiState.value.isUsernameAvailable,
            isCheckingUsername = false
        )

        if (trimmed.isBlank() || lower == _uiState.value.initialUsername.lowercase()) {
            return
        }

        if (!lower.matches(USERNAME_REGEX)) {
            _uiState.value = _uiState.value.copy(
                usernameError = "Username must be 3-20 chars: letters, numbers, dots, underscores, starting with letter/number",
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

    private fun save() {
        val name = _uiState.value.name.trim()
        val username = _uiState.value.username.trim()
        val initialUsername = _uiState.value.initialUsername

        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(nameError = "Name cannot be empty")
            return
        }

        val usernameChanged = username.lowercase() != initialUsername.lowercase()
        if (usernameChanged) {
            if (username.isBlank()) {
                _uiState.value = _uiState.value.copy(usernameError = "Username cannot be empty")
                return
            }
            if (_uiState.value.isUsernameAvailable != true) {
                _uiState.value = _uiState.value.copy(usernameError = _uiState.value.usernameError ?: "Username is not available")
                return
            }
        }

        _uiState.value = _uiState.value.copy(isLoading = true, nameError = null, usernameError = null, error = null)
        viewModelScope.launch {
            if (usernameChanged) {
                when (val userResult = userRepository.changeUsername(currentUserId, initialUsername, username)) {
                    is Result.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            usernameError = userResult.exception.message ?: "Couldn't update your username",
                            isUsernameAvailable = false
                        )
                        return@launch
                    }
                    else -> {}
                }
            }

            val authResult = authRepository.updateDisplayName(name)
            if (authResult is Result.Error) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = authResult.exception.message ?: "Couldn't update your name"
                )
                return@launch
            }

            when (val result = userRepository.updateName(currentUserId, name)) {
                is Result.Success<*> ->
                    _uiState.value = _uiState.value.copy(isLoading = false, isSaved = true)
                is Result.Error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = result.exception.message ?: "Couldn't update your profile"
                    )
                else -> {}
            }
        }
    }
}