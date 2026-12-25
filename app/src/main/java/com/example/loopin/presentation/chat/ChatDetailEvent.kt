package com.example.loopin.presentation.chat

import com.example.loopin.domain.model.Message

sealed class ChatDetailEvent {
    data class MessageTextChanged(val text: String) : ChatDetailEvent()
    object SendClicked : ChatDetailEvent()
    data class ImageSelected(val uri: android.net.Uri) : ChatDetailEvent()
    object ClearHistoryClicked : ChatDetailEvent()
    object LoadMoreMessages : ChatDetailEvent()
    object ErrorShown : ChatDetailEvent()

    data class ReplyRequested(val message: Message) : ChatDetailEvent()
    object ReplyCancelled : ChatDetailEvent()

    /** Picking the emoji the user already reacted with removes their reaction. */
    data class ReactionSelected(val message: Message, val emoji: String) : ChatDetailEvent()
    data class DeleteForEveryoneConfirmed(val message: Message) : ChatDetailEvent()
    object UnblockClicked : ChatDetailEvent()

    /** The chat is (or is no longer) actually on screen; messages are only marked read while it is. */
    data class ScreenVisibilityChanged(val isVisible: Boolean) : ChatDetailEvent()
}
