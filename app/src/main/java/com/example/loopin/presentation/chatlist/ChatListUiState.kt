package com.example.loopin.presentation.chatlist

import com.example.loopin.domain.model.Chat

data class ChatListUiState (
    val chats: List<Chat> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val newChatUid: String = "",
    val showNewChatDialog: Boolean = false
)