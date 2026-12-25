package com.example.loopin.presentation.profile.editprofile

import com.example.loopin.core.util.UsernameRules
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.example.loopin.domain.model.MAX_ABOUT_LENGTH
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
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
class EditProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val dispatcherProvider: DispatcherProvider,
    @ApplicationContext private val context: Context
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
            uid = currentUserId,
            name = currentAuth?.name.orEmpty(),
            email = currentAuth?.email.orEmpty()
        )

        viewModelScope.launch {
            when (val result = userRepository.getUserById(currentUserId)) {
                is Result.Success -> {
                    val user = result.data
                    _uiState.value = _uiState.value.copy(
                        username = user?.username.orEmpty(),
                        initialUsername = user?.username.orEmpty(),
                        about = user?.about.orEmpty(),
                        initialAbout = user?.about.orEmpty(),
                        photoVersion = user?.photoVersion ?: 0L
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

            is EditProfileEvent.AboutChanged ->
                _uiState.value = _uiState.value.copy(about = event.about.take(MAX_ABOUT_LENGTH))

            is EditProfileEvent.PhotoPicked -> savePhoto(event.uri)

            is EditProfileEvent.RemovePhotoClicked -> removePhoto()

            is EditProfileEvent.SaveClicked -> save()
        }
    }

    // The photo is saved as soon as it is picked, separately from the Save button.

    private fun savePhoto(uri: Uri) {
        if (_uiState.value.isSavingPhoto) return
        _uiState.value = _uiState.value.copy(isSavingPhoto = true, error = null)
        viewModelScope.launch {
            val bytes = withContext(dispatcherProvider.io) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            val result = if (bytes == null) {
                Result.Error(IllegalArgumentException("This image couldn't be read. Try a different one."))
            } else {
                userRepository.setProfilePhoto(currentUserId, bytes)
            }
            finishPhotoChange(result, "Couldn't save your photo")
        }
    }

    private fun removePhoto() {
        if (_uiState.value.isSavingPhoto || _uiState.value.photoVersion == 0L) return
        _uiState.value = _uiState.value.copy(isSavingPhoto = true, error = null)
        viewModelScope.launch {
            finishPhotoChange(userRepository.removeProfilePhoto(currentUserId), "Couldn't remove your photo")
        }
    }

    private suspend fun finishPhotoChange(result: Result<Unit>, fallbackError: String) {
        if (result is Result.Error) {
            _uiState.value = _uiState.value.copy(
                isSavingPhoto = false,
                error = result.exception.message ?: fallbackError
            )
            return
        }
        val version = (userRepository.getUserById(currentUserId) as? Result.Success)?.data?.photoVersion ?: 0L
        _uiState.value = _uiState.value.copy(isSavingPhoto = false, photoVersion = version)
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

        if (trimmed.isBlank() || lower == _uiState.value.initialUsername.lowercase()) {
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

    private fun save() {
        if (_uiState.value.isLoading) return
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

            val about = _uiState.value.about.trim()
            if (about != _uiState.value.initialAbout) {
                val aboutResult = userRepository.updateAbout(currentUserId, about)
                if (aboutResult is Result.Error) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = aboutResult.exception.message ?: "Couldn't update your about line"
                    )
                    return@launch
                }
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