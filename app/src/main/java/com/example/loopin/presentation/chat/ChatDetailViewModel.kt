package com.example.loopin.presentation.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatDetailViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chatId: String = savedStateHandle["chat_id"] ?: ""

    private val _uiState = MutableStateFlow(ChatDetailUiState(chatId = chatId))
    val uiState = _uiState.asStateFlow()

    private val currentUserId: String
        get() = authRepository.getCurrentUser()?.uid ?: ""

    init {
        _uiState.value = _uiState.value.copy(currentUserId = currentUserId)
        loadMessages()
    }

    private fun loadMessages() {
        viewModelScope.launch {
            chatRepository.getMessages(chatId).collect { result ->
                when (result) {
                    is Result.Loading ->
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    is Result.Success<*> ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            messages = result.data as List<Message>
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

    fun onEvent(event: ChatDetailEvent) {
        when (event) {
            is ChatDetailEvent.MessageTextChanged ->
                _uiState.value = _uiState.value.copy(messageText = event.text)
            is ChatDetailEvent.SendClicked -> sendMessage()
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
}