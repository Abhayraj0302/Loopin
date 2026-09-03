package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String>
    fun getChats(currentUserId: String): Flow<Result<List<Chat>>>
    fun getMessages(chatId: String): Flow<Result<List<Message>>>
    suspend fun sendMessage(chatId: String, message: Message): Result<Unit>
}
