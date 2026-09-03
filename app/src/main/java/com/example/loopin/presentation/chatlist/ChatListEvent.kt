package com.example.loopin.presentation.chatlist

sealed class ChatListEvent {
    data class ChatClicked(val chatId: String) : ChatListEvent()
    object NewChatClicked : ChatListEvent()
    data class NewChatUidChanged(val uid: String) : ChatListEvent()
    object StartChatConfirmed : ChatListEvent()
    object DismissNewChatDialog : ChatListEvent()
}