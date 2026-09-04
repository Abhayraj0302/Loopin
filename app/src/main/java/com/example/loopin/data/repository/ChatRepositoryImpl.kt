package com.example.loopin.data.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.repository.ChatRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val CHATS_COLLECTION = "chats"
private const val MESSAGES_COLLECTION = "messages"

class ChatRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ChatRepository {

    private fun chatsRef() = firestore.collection(CHATS_COLLECTION)

    override suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String> {
        return try {
            val chatId = listOf(currentUserId, otherUserId).sorted().joinToString("_")
            val chatRef = chatsRef().document(chatId)
            val snapshot = chatRef.get().await()

            if (!snapshot.exists()) {
                val newChat = Chat(
                    id = chatId,
                    participants = listOf(currentUserId, otherUserId),
                    unreadCounts = mapOf(currentUserId to 0L, otherUserId to 0L)
                )
                chatRef.set(newChat).await()
            }
            Result.Success(chatId)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override fun getChats(currentUserId: String): Flow<Result<List<Chat>>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef()
            .whereArrayContains("participants", currentUserId)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("ChatRepositoryImpl", "getChats snapshot listener error (${error.code}): ${error.message}", error)
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                val chats = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Chat::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.Success(chats))
            }
        awaitClose { subscription.remove() }
    }

    override fun observeChat(chatId: String): Flow<Result<Chat>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef().document(chatId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                val chat = snapshot?.toObject(Chat::class.java)?.copy(id = snapshot.id)
                if (chat != null) {
                    trySend(Result.Success(chat))
                }
            }
        awaitClose { subscription.remove() }
    }

    override fun getMessages(chatId: String): Flow<Result<List<Message>>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef().document(chatId)
            .collection(MESSAGES_COLLECTION)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Message::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(Result.Success(messages))
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun sendMessage(chatId: String, message: Message): Result<Unit> {
        return try {
            val chatRef = chatsRef().document(chatId)
            val messageRef = chatRef.collection(MESSAGES_COLLECTION).document()
            val finalMessage = message.copy(id = messageRef.id, chatId = chatId)

            messageRef.set(finalMessage).await()

            val chatSnapshot = chatRef.get().await()
            val chat = chatSnapshot.toObject(Chat::class.java)
            val lastMsgText = if (message.type == "image" && message.text.isBlank()) "📷 Photo" else message.text
            val updates = mutableMapOf<String, Any>(
                "lastMessage" to lastMsgText,
                "lastMessageTimestamp" to message.timestamp,
                "lastMessageSenderId" to message.senderId,
                "unreadCounts.${message.senderId}" to 0L
            )
            chat?.participants
                ?.filter { it != message.senderId }
                ?.forEach { otherUid ->
                    updates["unreadCounts.$otherUid"] = FieldValue.increment(1)
                }

            chatRef.update(updates).await()

            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun markChatAsRead(chatId: String, userId: String): Result<Unit> {
        return try {
            chatsRef().document(chatId).update("unreadCounts.$userId", 0L).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun markMessagesAsRead(chatId: String, readerId: String): Result<Unit> {
        return try {
            val unreadQuery = chatsRef().document(chatId)
                .collection(MESSAGES_COLLECTION)
                .whereNotEqualTo("senderId", readerId)
                .get()
                .await()

            val batch = firestore.batch()
            var count = 0
            for (doc in unreadQuery.documents) {
                val status = doc.getString("status")
                if (status != "Read") {
                    batch.update(doc.reference, "status", "Read")
                    count++
                }
            }
            if (count > 0) {
                batch.commit().await()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun setTyping(chatId: String, uid: String, isTyping: Boolean): Result<Unit> {
        return try {
            val update = if (isTyping) {
                mapOf<String, Any>("typingUsers.$uid" to System.currentTimeMillis())
            } else {
                mapOf<String, Any>("typingUsers.$uid" to FieldValue.delete())
            }
            chatsRef().document(chatId).update(update).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun sendImageMessage(
        chatId: String,
        senderId: String,
        imageBytes: ByteArray
    ): Result<Unit> {
        return try {
            val compressed = compressImage(imageBytes)
            val base64 = android.util.Base64.encodeToString(compressed, android.util.Base64.NO_WRAP)

            if (base64.length > 700_000) {
                return Result.Error(Exception("Image too large even after compression. Try a smaller photo."))
            }

            val message = Message(
                chatId = chatId,
                senderId = senderId,
                text = "",
                type = "image",
                mediaUrl = base64
            )
            sendMessage(chatId, message)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun clearChatForUser(chatId: String, userId: String): Result<Unit> {
        return try {
            if (chatId.isBlank() || userId.isBlank()) return Result.Success(Unit)
            chatsRef().document(chatId).update("clearedAt.$userId", System.currentTimeMillis()).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun hideChatForUser(chatId: String, userId: String): Result<Unit> {
        return try {
            if (chatId.isBlank() || userId.isBlank()) return Result.Success(Unit)
            chatsRef().document(chatId).update("hiddenAt.$userId", System.currentTimeMillis()).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    private fun compressImage(bytes: ByteArray): ByteArray {
        val original = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val maxDimension = 1024
        val scale = minOf(
            1f,
            maxDimension.toFloat() / maxOf(original.width, original.height)
        )
        val resized = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt(),
                (original.height * scale).toInt(),
                true
            )
        } else original

        val output = java.io.ByteArrayOutputStream()
        resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 60, output)
        return output.toByteArray()
    }
}