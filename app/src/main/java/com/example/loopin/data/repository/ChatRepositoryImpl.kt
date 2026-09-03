package com.example.loopin.data.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.repository.ChatRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ChatRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ChatRepository {

    override suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String> {
        return try {
            val chatId = listOf(currentUserId, otherUserId).sorted().joinToString("_")
            val chatRef = firestore.collection("chats").document(chatId)
            val snapshot = chatRef.get().await()

            if (!snapshot.exists()) {
                val newChat = Chat(
                    id = chatId,
                    participants = listOf(currentUserId, otherUserId)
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
        val subscription = firestore.collection("chats")
            .whereArrayContains("participants", currentUserId)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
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

    override fun getMessages(chatId: String): Flow<Result<List<Message>>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = firestore.collection("chats").document(chatId)
            .collection("messages")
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
            val chatRef = firestore.collection("chats").document(chatId)
            val messageRef = chatRef.collection("messages").document()
            val finalMessage = message.copy(id = messageRef.id, chatId = chatId)

            messageRef.set(finalMessage).await()
            chatRef.update(
                mapOf(
                    "lastMessage" to message.text,
                    "lastMessageTimestamp" to message.timestamp,
                    "lastMessageSenderId" to message.senderId
                )
            ).await()

            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
}