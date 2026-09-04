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
import javax.inject.Inject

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

            when (val result = userRepository.getUserById(currentUser.uid)) {
                is Result.Success -> {
                    val user = result.data
                    if (user?.username.isNullOrBlank()) {
                        _startDestination.value = Routes.USERNAME_SETUP.route
                    } else {
                        _startDestination.value = Routes.CHATLIST.route
                    }
                }
                else -> {
                    _startDestination.value = Routes.CHATLIST.route
                }
            }
        }
    }
}
