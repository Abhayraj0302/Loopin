package com.example.loopin.presentation.chat

import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.User

data class ChatDetailUiState(
    val chatId: String = "",
    val currentUserId: String = "",
    val otherUser: User? = null,
    val messages: List<Message> = emptyList(),
    val messageText: String = "",
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null,
    val otherUserIsTyping: Boolean = false
)