package com.example.loopin.presentation.chatlist

import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.User

data class ChatListItem(
    val chat: Chat,
    val otherUser: User?,
    val unreadCount: Int = 0,
    val isOnline: Boolean = false
)

data class ChatListUiState(
    val items: List<ChatListItem> = emptyList(),
    val currentUser: User? = null,
    val currentUserId: String = "",
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    /** The chat list itself failed to load. */
    val loadError: String? = null,
    /** A one-off failure (for example deleting a chat) to show briefly. */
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
            val query = searchQuery.trim().removePrefix("@")
            items.filter { item ->
                item.otherUser?.name.orEmpty().contains(query, ignoreCase = true) ||
                    item.otherUser?.username.orEmpty().contains(query, ignoreCase = true) ||
                    item.chat.lastMessage.contains(query, ignoreCase = true)
            }
        }
}
