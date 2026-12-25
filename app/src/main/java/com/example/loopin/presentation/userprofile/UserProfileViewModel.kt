package com.example.loopin.presentation.userprofile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.core.util.tickerFlow
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val SHARED_PHOTO_LIMIT = 12
private const val PRESENCE_REFRESH_MILLIS = 30_000L

data class UserProfileUiState(
    val userId: String = "",
    val user: User? = null,
    val isUserLoaded: Boolean = false,
    val isOnline: Boolean = false,
    /** Newest first. */
    val photos: List<Message> = emptyList(),
    val isLoadingPhotos: Boolean = true,
    val hasChat: Boolean = false,
    val isBlockedByMe: Boolean = false,
    val isUpdatingBlock: Boolean = false,
    /** A one-off note to show briefly. */
    val message: String? = null
)

sealed class UserProfileEvent {
    object BlockToggleConfirmed : UserProfileEvent()
    object ClearChatConfirmed : UserProfileEvent()
    object MessageShown : UserProfileEvent()
}

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository,
    authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val userId: String = savedStateHandle["user_id"] ?: ""
    private val chatId: String = savedStateHandle["chat_id"] ?: ""
    private val currentUserId: String = authRepository.getCurrentUser()?.uid.orEmpty()

    private val seedUser = userRepository.peekUser(userId)
    private val _uiState = MutableStateFlow(
        UserProfileUiState(
            userId = userId,
            user = seedUser,
            isUserLoaded = seedUser != null,
            isOnline = seedUser?.isActive() == true,
            hasChat = chatId.isNotBlank(),
            isLoadingPhotos = chatId.isNotBlank()
        )
    )
    val uiState = _uiState.asStateFlow()

    private var photosRequested = false

    init {
        viewModelScope.launch {
            combine(
                userRepository.observeUser(userId),
                tickerFlow(PRESENCE_REFRESH_MILLIS)
            ) { user, now -> user to (user?.isActive(now) == true) }
                .collect { (user, online) ->
                    _uiState.update { it.copy(user = user, isUserLoaded = true, isOnline = online) }
                }
        }
        if (chatId.isNotBlank() && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                chatRepository.observeChat(chatId).collect { result ->
                    if (result !is Result.Success) return@collect
                    val chat = result.data
                    _uiState.update { it.copy(isBlockedByMe = currentUserId in chat.blockedBy) }
                    if (!photosRequested) {
                        photosRequested = true
                        loadPhotos(clearedAt = chat.clearedAtFor(currentUserId))
                    }
                }
            }
        }
    }

    fun onEvent(event: UserProfileEvent) {
        when (event) {
            is UserProfileEvent.BlockToggleConfirmed -> toggleBlock()
            is UserProfileEvent.ClearChatConfirmed -> clearChat()
            is UserProfileEvent.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun loadPhotos(clearedAt: Long) {
        viewModelScope.launch {
            val photos = (chatRepository.getSharedPhotos(chatId, SHARED_PHOTO_LIMIT) as? Result.Success)
                ?.data
                ?.filter { it.timestamp > clearedAt }
                .orEmpty()
            _uiState.update { it.copy(photos = photos, isLoadingPhotos = false) }
        }
    }

    private fun toggleBlock() {
        val state = _uiState.value
        if (state.isUpdatingBlock || chatId.isBlank()) return
        val block = !state.isBlockedByMe
        _uiState.update { it.copy(isUpdatingBlock = true) }
        viewModelScope.launch {
            val result = chatRepository.setBlocked(chatId, currentUserId, block)
            _uiState.update {
                it.copy(
                    isUpdatingBlock = false,
                    message = when {
                        result is Result.Error -> "Couldn't update. Check your connection and try again."
                        block -> "Blocked. Neither of you can send messages in this chat."
                        else -> "Unblocked."
                    }
                )
            }
        }
    }

    private fun clearChat() {
        if (chatId.isBlank()) return
        viewModelScope.launch {
            val result = chatRepository.clearChatForUser(chatId, currentUserId)
            _uiState.update {
                if (result is Result.Error) {
                    it.copy(message = "Couldn't clear the chat. Try again.")
                } else {
                    it.copy(message = "Chat cleared for you.", photos = emptyList())
                }
            }
        }
    }
}
