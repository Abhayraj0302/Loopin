package com.example.loopin.presentation.chat

import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.User

data class ChatDetailUiState(
    val chatId: String = "",
    val currentUserId: String = "",
    val otherUserId: String = "",
    val otherUser: User? = null,
    /** False until the other person's profile has arrived, so nothing misleading shows meanwhile. */
    val isOtherUserLoaded: Boolean = false,
    val otherUserIsOnline: Boolean = false,
    val otherUserIsTyping: Boolean = false,
    /** Messages sent at or before this moment have been read by the other user. */
    val otherUserLastReadAt: Long = 0L,
    /** Ordered oldest to newest. */
    val messages: List<Message> = emptyList(),
    val messageText: String = "",
    /** The message the next one will answer, shown above the input. */
    val replyingTo: Message? = null,
    val isBlockedByMe: Boolean = false,
    val isBlockedByOther: Boolean = false,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMoreMessages: Boolean = false,
    val isPreparingImage: Boolean = false,
    val error: String? = null) {
    val canSend: Boolean
        get() = chatId.isNotBlank() && currentUserId.isNotBlank() && !isBlockedByMe && !isBlockedByOther
}
