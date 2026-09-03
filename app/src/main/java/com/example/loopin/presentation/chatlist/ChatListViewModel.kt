package com.example.loopin.presentation.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository
): ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState = _uiState.asStateFlow()

    private val _navigateToChat = MutableSharedFlow<String>()
    val navigateToChat = _navigateToChat.asSharedFlow()

    private val CurrentUserId : String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        loadChats()
    }

    private fun loadChats() {
        viewModelScope.launch {
            chatRepository.getChats(CurrentUserId).collect { result ->
                when (result) {
                    is Result.Loading ->
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    is Result.Success<*> ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            chats = result.data as List<Chat>
                        )
                    is Result.Error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = result.exception.message
                        )
                }
            }
        }
    }

    fun onEvent(event: ChatListEvent){
        when (event) {
            is ChatListEvent.ChatClicked -> { /* handled via navigateToChat below if needed */ }
            is ChatListEvent.NewChatClicked ->
                _uiState.value = _uiState.value.copy(showNewChatDialog = true)
            is ChatListEvent.NewChatUidChanged ->
                _uiState.value = _uiState.value.copy(newChatUid = event.uid)
            is ChatListEvent.DismissNewChatDialog ->
                _uiState.value = _uiState.value.copy(showNewChatDialog = false, newChatUid = "")
            is ChatListEvent.StartChatConfirmed -> startChat()
        }
    }

    private fun startChat() {
        val otherUid = _uiState.value.newChatUid.trim()
        if (otherUid.isEmpty() || otherUid == CurrentUserId) return

        viewModelScope.launch {
            when (val result = chatRepository.getOrCreateChat(CurrentUserId, otherUid)) {
                is Result.Success<*> -> {
                    _uiState.value = _uiState.value.copy(showNewChatDialog = false, newChatUid = "")
                    _navigateToChat.emit(result.data as String)
                }
                is Result.Error ->
                    _uiState.value = _uiState.value.copy(error = result.exception.message)
                else -> {}
            }
        }
    }
}
