package com.example.loopin.presentation.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatDetailViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chatId: String = savedStateHandle["chat_id"] ?: ""
    private var typingStopJob: Job? = null

    private val _uiState = MutableStateFlow(ChatDetailUiState(chatId = chatId))
    val uiState = _uiState.asStateFlow()

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    private var otherUserJob: Job? = null
    private var lastOtherUid: String? = null

    init {
        _uiState.value = _uiState.value.copy(currentUserId = currentUserId)
        observeChatMeta()
        loadMessages()
        markAsRead()
    }

    private var currentClearedAt: Long = 0L
    private var rawMessages: List<Message> = emptyList()

    private fun observeChatMeta() {
        viewModelScope.launch {
            chatRepository.observeChat(chatId).collect { result ->
                if (result is Result.Success<*>) {
                    val chat = result.data as com.example.loopin.domain.model.Chat
                    val otherUid = chat.otherParticipant(currentUserId)
                    currentClearedAt = chat.clearedAtFor(currentUserId)
                    _uiState.value = _uiState.value.copy(
                        otherUserIsTyping = chat.isTyping(otherUid),
                        messages = rawMessages.filter { it.timestamp > currentClearedAt }
                    )
                    if (otherUid.isNotBlank() && otherUid != lastOtherUid) {
                        lastOtherUid = otherUid
                        otherUserJob?.cancel()
                        otherUserJob = viewModelScope.launch {
                            userRepository.observeUser(otherUid).collect { user ->
                                _uiState.value = _uiState.value.copy(otherUser = user)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadMessages() {
        viewModelScope.launch {
            chatRepository.getMessages(chatId).collect { result ->
                when (result) {
                    is Result.Loading ->
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    is Result.Success<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        rawMessages = result.data as List<Message>
                        val filtered = rawMessages.filter { it.timestamp > currentClearedAt }
                        _uiState.value = _uiState.value.copy(isLoading = false, messages = filtered)
                        markAsRead()
                    }
                    is Result.Error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = result.exception.message
                        )
                }
            }
        }
    }

    private fun markAsRead() {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            chatRepository.markChatAsRead(chatId, currentUserId)
            chatRepository.markMessagesAsRead(chatId, currentUserId)
        }
    }

    fun onEvent(event: ChatDetailEvent) {
        when (event) {
            is ChatDetailEvent.MessageTextChanged -> {
                _uiState.value = _uiState.value.copy(messageText = event.text)
                notifyTyping()
            }
            is ChatDetailEvent.SendClicked -> sendMessage()
            is ChatDetailEvent.ImageSelected -> sendImage(event.bytes)
            is ChatDetailEvent.ClearHistoryClicked -> clearHistory()
        }
    }

    private fun clearHistory() {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            chatRepository.clearChatForUser(chatId, currentUserId)
        }
    }

    private fun notifyTyping() {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch { chatRepository.setTyping(chatId, currentUserId, true) }

        typingStopJob?.cancel()
        typingStopJob = viewModelScope.launch {
            delay(3000)
            chatRepository.setTyping(chatId, currentUserId, false)
        }
    }

    private fun sendImage(bytes: ByteArray) {
        if (_uiState.value.isSending) return
        _uiState.value = _uiState.value.copy(isSending = true)
        viewModelScope.launch {
            when (val result = chatRepository.sendImageMessage(chatId, currentUserId, bytes)) {
                is Result.Error ->
                    _uiState.value = _uiState.value.copy(
                        isSending = false,
                        error = result.exception.message
                    )
                else ->
                    _uiState.value = _uiState.value.copy(isSending = false)
            }
        }
    }

    private fun sendMessage() {
        val text = _uiState.value.messageText.trim()
        if (text.isEmpty() || _uiState.value.isSending) return

        val message = Message(
            chatId = chatId,
            senderId = currentUserId,
            text = text
        )

        _uiState.value = _uiState.value.copy(isSending = true, messageText = "")

        typingStopJob?.cancel()
        viewModelScope.launch { chatRepository.setTyping(chatId, currentUserId, false) }

        viewModelScope.launch {
            when (val result = chatRepository.sendMessage(chatId, message)) {
                is Result.Error ->
                    _uiState.value = _uiState.value.copy(
                        isSending = false,
                        error = result.exception.message
                    )
                else ->
                    _uiState.value = _uiState.value.copy(isSending = false)
            }
        }
    }

    override fun onCleared() {
        if (chatId.isNotBlank() && currentUserId.isNotBlank()) {
            // Use a separate launch to ensure it finishes even as scope starts cancelling
            viewModelScope.launch {
                chatRepository.setTyping(chatId, currentUserId, false)
            }
        }
        super.onCleared()
    }
}