package com.example.loopin.presentation.chatlist

sealed class ChatListEvent {
    data class ChatClicked(val chatId: String) : ChatListEvent()
    object NewChatClicked : ChatListEvent()
    data class NewChatUsernameChanged(val username: String) : ChatListEvent()
    object StartChatConfirmed : ChatListEvent()
    object DismissNewChatDialog : ChatListEvent()
    data class SearchQueryChanged(val query: String) : ChatListEvent()
    object ProfileClicked : ChatListEvent()
    data class DeleteChatSwiped(val chatId: String) : ChatListEvent()
}