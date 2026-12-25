package com.example.loopin.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import com.example.loopin.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

private const val STARTUP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination = _startDestination.asStateFlow()

    init {
        checkStartDestination()
    }

    private fun checkStartDestination() {
        viewModelScope.launch {
            if (!authRepository.isUserLoggedIn()) {
                _startDestination.value = Routes.LOGIN.route
                return@launch
            }

            val currentUser = authRepository.getCurrentUser()
            if (currentUser == null) {
                _startDestination.value = Routes.LOGIN.route
                return@launch
            }

            // A returning user's profile is already on the device, so the app can open
            // straight away instead of waiting on the network at every launch.
            if (!userRepository.getCachedUser(currentUser.uid)?.username.isNullOrBlank()) {
                _startDestination.value = Routes.CHATLIST.route
                return@launch
            }

            val result = withTimeoutOrNull(STARTUP_TIMEOUT_MILLIS) {
                userRepository.getUserById(currentUser.uid)
            }
            _startDestination.value =
                if (result is Result.Success && result.data?.username.isNullOrBlank()) {
                    Routes.USERNAME_SETUP.route
                } else {
                    // Offline or slow: let the user in; their cached chats still work.
                    Routes.CHATLIST.route
                }
        }
    }
}
