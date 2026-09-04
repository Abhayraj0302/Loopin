package com.example.loopin.presentation.chatlist

import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.User

data class ChatListItem(
    val chat: Chat,
    val otherUser: User?,
    val unreadCount: Int = 0
)

data class ChatListUiState(
    val items: List<ChatListItem> = emptyList(),
    val currentUser: User? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val newChatUsername: String = "",
    val showNewChatDialog: Boolean = false,
    val isStartingChat: Boolean = false,
    val newChatError: String? = null
) {
    val filteredItems: List<ChatListItem>
        get() = if (searchQuery.isBlank()) {
            items
        } else {
            items.filter { item ->
                val name = item.otherUser?.name.orEmpty()
                val lastMessage = item.chat.lastMessage
                name.contains(searchQuery, ignoreCase = true) ||
                        lastMessage.contains(searchQuery, ignoreCase = true)
            }
        }
}