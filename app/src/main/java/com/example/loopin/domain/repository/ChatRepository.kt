package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.ImageAttachment
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.MessagePage
import com.example.loopin.domain.model.ReplyInfo
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String>
    fun getChats(currentUserId: String): Flow<Result<List<Chat>>>
    fun observeChat(chatId: String): Flow<Result<Chat>>

    /** The newest [limit] messages of a chat, ordered oldest to newest. */
    fun getMessages(chatId: String, limit: Int): Flow<Result<List<Message>>>

    /**
     * One page of history: up to [limit] messages sent before [beforeMessageId],
     * ordered oldest to newest. Read once, not observed.
     */
    suspend fun getOlderMessages(chatId: String, beforeMessageId: String, limit: Int): Result<MessagePage>

    /**
     * Queues a text message. The message shows up in [getMessages] straight away as pending;
     * this call only returns once the server has accepted or rejected it.
     */
    suspend fun sendMessage(
        chatId: String,
        senderId: String,
        text: String,
        replyTo: ReplyInfo? = null
    ): Result<Unit>

    /** Downscales and compresses a picked image so it fits in a message. */
    suspend fun prepareImage(imageBytes: ByteArray): Result<ImageAttachment>

    /** Same delivery behaviour as [sendMessage]. */
    suspend fun sendImageMessage(
        chatId: String,
        senderId: String,
        image: ImageAttachment,
        replyTo: ReplyInfo? = null
    ): Result<Unit>

    /** Sets [userId]'s reaction on a message, or removes it when [emoji] is null. */
    suspend fun setReaction(chatId: String, messageId: String, userId: String, emoji: String?): Result<Unit>

    /**
     * Removes a message's content for both people. [isLatestMessage] says whether the chat
     * list preview should be replaced too.
     */
    suspend fun deleteMessageForEveryone(
        chatId: String,
        messageId: String,
        isLatestMessage: Boolean
    ): Result<Unit>

    /** Blocks or unblocks the chat on behalf of [userId]. */
    suspend fun setBlocked(chatId: String, userId: String, blocked: Boolean): Result<Unit>

    /** The most recent photos sent in a chat, newest first. Read once. */
    suspend fun getSharedPhotos(chatId: String, limit: Int): Result<List<Message>>

    /** Resets the unread counter and records that [userId] has read everything up to now. */
    suspend fun markChatAsRead(chatId: String, userId: String): Result<Unit>
    suspend fun setTyping(chatId: String, uid: String, isTyping: Boolean): Result<Unit>
    suspend fun clearChatForUser(chatId: String, userId: String): Result<Unit>

    /** Removes the chat from [userId]'s list and clears its history for them; the other person keeps theirs. */
    suspend fun deleteChatForUser(chatId: String, userId: String): Result<Unit>
}
