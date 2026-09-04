package com.example.loopin.presentation.profile.editprofile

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
class EditProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState = _uiState.asStateFlow()

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        val current = authRepository.getCurrentUser()
        _uiState.value = _uiState.value.copy(
            name = current?.name.orEmpty(),
            email = current?.email.orEmpty()
        )
    }

    fun onEvent(event: EditProfileEvent) {
        when (event) {
            is EditProfileEvent.NameChanged ->
                _uiState.value = _uiState.value.copy(name = event.name, nameError = null)
            is EditProfileEvent.SaveClicked -> save()
        }
    }

    private fun save() {
        val name = _uiState.value.name.trim()
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(nameError = "Name cannot be empty")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, nameError = null, error = null)
        viewModelScope.launch {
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
                        error = result.exception.message ?: "Couldn't update your name"
                    )
                else -> {}
            }
        }
    }
}