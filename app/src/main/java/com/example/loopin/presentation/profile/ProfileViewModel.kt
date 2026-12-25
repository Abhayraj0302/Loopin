package com.example.loopin.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    private val currentUserId: String = authRepository.getCurrentUser()?.uid.orEmpty()

    init {
        viewModelScope.launch {
            userRepository.observeUser(currentUserId).collect { user ->
                // The email only exists in Firebase Auth; it is not stored on the public profile.
                val authUser = authRepository.getCurrentUser()
                _uiState.value = _uiState.value.copy(
                    user = user?.copy(
                        email = authUser?.email.orEmpty(),
                        // Older profiles have no stored date; the sign-in account always does.
                        createdAt = user.createdAt.takeIf { it > 0L } ?: (authUser?.createdAt ?: 0L)
                    ) ?: authUser
                )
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
            // Go offline while still signed in; after sign-out the write would be rejected.
            withTimeoutOrNull(2_000L) { userRepository.setOnlineStatus(currentUserId, false) }
            authRepository.logout()
            _uiState.value = _uiState.value.copy(isLoggingOut = false, loggedOut = true)
        }
    }
}