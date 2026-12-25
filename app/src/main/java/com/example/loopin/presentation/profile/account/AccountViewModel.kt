package com.example.loopin.presentation.profile.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val MIN_PASSWORD_LENGTH = 6

data class AccountUiState(
    val email: String = "",
    /** Null until the server has answered. */
    val isEmailVerified: Boolean? = null,
    val isSendingVerification: Boolean = false,
    val verificationSent: Boolean = false,

    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val isChangingPassword: Boolean = false,
    val passwordChanged: Boolean = false,

    val showDeleteDialog: Boolean = false,
    val deletePassword: String = "",
    val deleteError: String? = null,
    val isDeleting: Boolean = false,
    val accountDeleted: Boolean = false,

    /** A one-off message to show briefly. */
    val message: String? = null
)

sealed class AccountEvent {
    object ScreenResumed : AccountEvent()
    object SendVerificationClicked : AccountEvent()
    data class CurrentPasswordChanged(val value: String) : AccountEvent()
    data class NewPasswordChanged(val value: String) : AccountEvent()
    data class ConfirmPasswordChanged(val value: String) : AccountEvent()
    object ChangePasswordClicked : AccountEvent()
    object DeleteAccountClicked : AccountEvent()
    data class DeletePasswordChanged(val value: String) : AccountEvent()
    object DeleteConfirmed : AccountEvent()
    object DeleteDismissed : AccountEvent()
    object MessageShown : AccountEvent()
}

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AccountUiState(email = authRepository.getCurrentUser()?.email.orEmpty())
    )
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: AccountEvent) {
        when (event) {
            // Checked each time the screen comes back, so tapping the link in the email
            // and returning to the app shows the new status.
            is AccountEvent.ScreenResumed -> refreshVerification()
            is AccountEvent.SendVerificationClicked -> sendVerification()
            is AccountEvent.CurrentPasswordChanged ->
                _uiState.update { it.copy(currentPassword = event.value, currentPasswordError = null, passwordChanged = false) }
            is AccountEvent.NewPasswordChanged ->
                _uiState.update { it.copy(newPassword = event.value, newPasswordError = null, passwordChanged = false) }
            is AccountEvent.ConfirmPasswordChanged ->
                _uiState.update { it.copy(confirmPassword = event.value, confirmPasswordError = null, passwordChanged = false) }
            is AccountEvent.ChangePasswordClicked -> changePassword()
            is AccountEvent.DeleteAccountClicked ->
                _uiState.update { it.copy(showDeleteDialog = true, deletePassword = "", deleteError = null) }
            is AccountEvent.DeletePasswordChanged ->
                _uiState.update { it.copy(deletePassword = event.value, deleteError = null) }
            is AccountEvent.DeleteConfirmed -> deleteAccount()
            is AccountEvent.DeleteDismissed ->
                if (!_uiState.value.isDeleting) _uiState.update { it.copy(showDeleteDialog = false) }
            is AccountEvent.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun refreshVerification() {
        viewModelScope.launch {
            val result = authRepository.refreshEmailVerified()
            if (result is Result.Success) _uiState.update { it.copy(isEmailVerified = result.data) }
        }
    }

    private fun sendVerification() {
        if (_uiState.value.isSendingVerification) return
        _uiState.update { it.copy(isSendingVerification = true) }
        viewModelScope.launch {
            val result = authRepository.sendEmailVerification()
            _uiState.update {
                it.copy(
                    isSendingVerification = false,
                    verificationSent = result is Result.Success,
                    message = (result as? Result.Error)?.exception?.message
                )
            }
        }
    }

    private fun changePassword() {
        val state = _uiState.value
        if (state.isChangingPassword) return

        val currentError = if (state.currentPassword.isEmpty()) "Enter your current password" else null
        val newError = when {
            state.newPassword.length < MIN_PASSWORD_LENGTH ->
                "Use at least $MIN_PASSWORD_LENGTH characters"
            state.newPassword == state.currentPassword -> "Choose a password you haven't just used"
            else -> null
        }
        val confirmError = if (state.confirmPassword != state.newPassword) "Passwords do not match" else null
        if (currentError != null || newError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    currentPasswordError = currentError,
                    newPasswordError = newError,
                    confirmPasswordError = confirmError
                )
            }
            return
        }

        _uiState.update { it.copy(isChangingPassword = true) }
        viewModelScope.launch {
            when (val result = authRepository.changePassword(state.currentPassword, state.newPassword)) {
                is Result.Error -> {
                    val message = result.exception.message ?: "Couldn't change your password"
                    val aboutNewPassword = message.contains("weak", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            currentPasswordError = if (aboutNewPassword) null else message,
                            newPasswordError = if (aboutNewPassword) message else null
                        )
                    }
                }
                else -> _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        passwordChanged = true,
                        currentPassword = "",
                        newPassword = "",
                        confirmPassword = ""
                    )
                }
            }
        }
    }

    private fun deleteAccount() {
        val state = _uiState.value
        if (state.isDeleting) return
        if (state.deletePassword.isEmpty()) {
            _uiState.update { it.copy(deleteError = "Enter your password to confirm") }
            return
        }
        val uid = authRepository.getCurrentUser()?.uid ?: return

        _uiState.update { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            // Confirming the password first means the final step can't be refused for
            // being signed in too long ago, after the profile is already gone.
            val reauth = authRepository.reauthenticate(state.deletePassword)
            if (reauth is Result.Error) {
                failDeleting(reauth.exception.message ?: "Couldn't confirm your password")
                return@launch
            }

            val username = (userRepository.getUserById(uid) as? Result.Success)?.data?.username.orEmpty()
            if (userRepository.deleteAccountData(uid, username) is Result.Error) {
                failDeleting("Couldn't delete your profile. Check your connection and try again.")
                return@launch
            }

            when (val result = authRepository.deleteCurrentUser()) {
                is Result.Error -> failDeleting(result.exception.message ?: "Couldn't delete your account")
                else -> _uiState.update {
                    it.copy(isDeleting = false, showDeleteDialog = false, accountDeleted = true)
                }
            }
        }
    }

    private fun failDeleting(message: String) {
        _uiState.update { it.copy(isDeleting = false, deleteError = message) }
    }
}
