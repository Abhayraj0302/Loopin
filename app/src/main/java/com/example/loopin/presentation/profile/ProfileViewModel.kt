package com.example.loopin.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        viewModelScope.launch {
            userRepository.observeUser(currentUserId).collect { user ->
                _uiState.value = _uiState.value.copy(user = user ?: authRepository.getCurrentUser())
            }
        }
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.LogoutClicked ->
                _uiState.value = _uiState.value.copy(showLogoutConfirm = true)
            is ProfileEvent.LogoutDismissed ->
                _uiState.value = _uiState.value.copy(showLogoutConfirm = false)
            is ProfileEvent.LogoutConfirmed -> logout()
        }
    }

    private fun logout() {
        _uiState.value = _uiState.value.copy(isLoggingOut = true, showLogoutConfirm = false)
        viewModelScope.launch {
            authRepository.Logout()
            _uiState.value = _uiState.value.copy(isLoggingOut = false, loggedOut = true)
        }
    }
}