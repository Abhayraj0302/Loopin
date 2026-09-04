package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String>
    fun getChats(currentUserId: String): Flow<Result<List<Chat>>>
    fun observeChat(chatId: String) : Flow<Result<Chat>>
    fun getMessages(chatId: String): Flow<Result<List<Message>>>
    suspend fun sendMessage(chatId: String, message: Message): Result<Unit>
    suspend fun markChatAsRead(chatId : String , userId : String) : Result<Unit>
    suspend fun markMessagesAsRead(chatId: String, readerId: String): Result<Unit>
    suspend fun setTyping(chatId: String, uid: String, isTyping: Boolean): Result<Unit>
    suspend fun sendImageMessage(chatId: String, senderId: String, imageBytes: ByteArray): Result<Unit>
    suspend fun clearChatForUser(chatId: String, userId: String): Result<Unit>
    suspend fun hideChatForUser(chatId: String, userId: String): Result<Unit>
}
