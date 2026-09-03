package com.example.loopin.presentation.chat

sealed class ChatDetailEvent {
    data class MessageTextChanged(val text: String) : ChatDetailEvent()
    object SendClicked : ChatDetailEvent()
}