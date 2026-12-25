package com.example.loopin.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
import com.example.loopin.data.remote.toChat
import com.example.loopin.data.remote.toMessage
import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.ImageAttachment
import com.example.loopin.domain.model.MAX_MESSAGE_LENGTH
import com.example.loopin.domain.model.MESSAGE_TYPE_IMAGE
import com.example.loopin.domain.model.MESSAGE_TYPE_TEXT
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.MessagePage
import com.example.loopin.domain.model.ReplyInfo
import com.example.loopin.domain.model.DELETED_MESSAGE_TEXT
import com.example.loopin.domain.model.IMAGE_PREVIEW_TEXT
import com.example.loopin.domain.model.REPLY_SNIPPET_LENGTH
import com.example.loopin.domain.repository.ChatRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.inject.Inject

private const val TAG = "ChatRepository"
private const val CHATS_COLLECTION = "chats"
private const val MESSAGES_COLLECTION = "messages"

private const val LAST_MESSAGE_PREVIEW_LENGTH = 200

// Images live inside the message document (the free Firebase plan has no file storage),
// so they are kept well under Firestore's 1 MB document limit.
private const val IMAGE_MAX_DIMENSION = 1080
private const val IMAGE_MAX_BYTES = 300 * 1024

class ChatRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val dispatcherProvider: DispatcherProvider
) : ChatRepository {

    // Snapshot callbacks are delivered here, so document mapping never runs on the main thread.
    private val callbackExecutor = dispatcherProvider.default.asExecutor()

    private fun chatsRef() = firestore.collection(CHATS_COLLECTION)

    override suspend fun getOrCreateChat(currentUserId: String, otherUserId: String): Result<String> =
        runCatchingResult {
            val chatId = Chat.idFor(currentUserId, otherUserId)
            val chatRef = chatsRef().document(chatId)

            if (!chatRef.get().await().exists()) {
                chatRef.set(
                    mapOf(
                        "participants" to listOf(currentUserId, otherUserId).sorted(),
                        "lastMessage" to "",
                        "lastMessageSenderId" to "",
                        "lastMessageTimestamp" to FieldValue.serverTimestamp(),
                        "unreadCounts" to mapOf(currentUserId to 0L, otherUserId to 0L)
                    )
                ).await()
            }
            chatId
        }

    override fun getChats(currentUserId: String): Flow<Result<List<Chat>>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef()
            .whereArrayContains("participants", currentUserId)
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener(callbackExecutor) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getChats listener failed (${error.code})", error)
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                val chats = snapshot?.documents?.mapNotNull { it.toChat() }.orEmpty()
                trySend(Result.Success(chats))
            }
        awaitClose { subscription.remove() }
    }

    override fun observeChat(chatId: String): Flow<Result<Chat>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef().document(chatId)
            .addSnapshotListener(callbackExecutor) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "observeChat listener failed (${error.code})", error)
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                snapshot?.toChat()?.let { trySend(Result.Success(it)) }
            }
        awaitClose { subscription.remove() }
    }

    override fun getMessages(chatId: String, limit: Int): Flow<Result<List<Message>>> = callbackFlow {
        trySend(Result.Loading)
        val subscription = chatsRef().document(chatId)
            .collection(MESSAGES_COLLECTION)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            // Metadata changes are included so a message flips from pending to sent
            // as soon as the server acknowledges it.
            .addSnapshotListener(callbackExecutor, MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "getMessages listener failed (${error.code})", error)
                    trySend(Result.Error(error))
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents
                    ?.mapNotNull { it.toMessage(chatId) }
                    ?.reversed()
                    .orEmpty()
                trySend(Result.Success(messages))
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun getOlderMessages(
        chatId: String,
        beforeMessageId: String,
        limit: Int
    ): Result<MessagePage> = runCatchingResult {
        val messagesRef = chatsRef().document(chatId).collection(MESSAGES_COLLECTION)
        // Paging from the document itself (not its millisecond time) keeps the exact position
        // even when two messages share a timestamp. It is normally already in the local cache.
        val anchorRef = messagesRef.document(beforeMessageId)
        val anchor = runCatching { anchorRef.get(Source.CACHE).await() }
            .getOrNull()
            ?.takeIf { it.exists() }
            ?: anchorRef.get().await()

        val snapshot = messagesRef
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .startAfter(anchor)
            .limit(limit.toLong())
            .get()
            .await()

        MessagePage(
            messages = snapshot.documents.mapNotNull { it.toMessage(chatId) }.reversed(),
            // Offline, the cache may simply not hold the rest; only the server knows the start.
            reachedStart = !snapshot.metadata.isFromCache && snapshot.size() < limit
        )
    }

    override suspend fun sendMessage(
        chatId: String,
        senderId: String,
        text: String,
        replyTo: ReplyInfo?
    ): Result<Unit> = runCatchingResult {
        val body = text.trim().take(MAX_MESSAGE_LENGTH)
        require(body.isNotEmpty()) { "Message is empty" }
        commitMessage(
            chatId = chatId,
            senderId = senderId,
            preview = body.take(LAST_MESSAGE_PREVIEW_LENGTH),
            fields = mapOf(
                "text" to body,
                "type" to MESSAGE_TYPE_TEXT,
                "mediaUrl" to "",
                "mediaWidth" to 0,
                "mediaHeight" to 0
            ) + replyTo.toFields()
        )
    }

    override suspend fun sendImageMessage(
        chatId: String,
        senderId: String,
        image: ImageAttachment,
        replyTo: ReplyInfo?
    ): Result<Unit> = runCatchingResult {
        commitMessage(
            chatId = chatId,
            senderId = senderId,
            preview = IMAGE_PREVIEW_TEXT,
            fields = mapOf(
                "text" to "",
                "type" to MESSAGE_TYPE_IMAGE,
                "mediaUrl" to image.base64,
                "mediaWidth" to image.width,
                "mediaHeight" to image.height
            ) + replyTo.toFields()
        )
    }

    private fun ReplyInfo?.toFields(): Map<String, Any> =
        if (this == null) {
            emptyMap()
        } else {
            mapOf(
                "replyToId" to messageId,
                "replyToSenderId" to senderId,
                "replyToText" to text.take(REPLY_SNIPPET_LENGTH)
            )
        }

    override suspend fun setReaction(
        chatId: String,
        messageId: String,
        userId: String,
        emoji: String?
    ): Result<Unit> = runCatchingResult {
        require(chatId.isNotBlank() && messageId.isNotBlank() && userId.isNotBlank()) { "Missing ids" }
        val value: Any = emoji ?: FieldValue.delete()
        chatsRef().document(chatId)
            .collection(MESSAGES_COLLECTION).document(messageId)
            .update("reactions.$userId", value)
            .await()
    }

    override suspend fun deleteMessageForEveryone(
        chatId: String,
        messageId: String,
        isLatestMessage: Boolean
    ): Result<Unit> = runCatchingResult {
        require(chatId.isNotBlank() && messageId.isNotBlank()) { "Missing ids" }
        val chatRef = chatsRef().document(chatId)
        val batch = firestore.batch().update(
            chatRef.collection(MESSAGES_COLLECTION).document(messageId),
            mapOf(
                "text" to "",
                "mediaUrl" to "",
                "mediaWidth" to 0,
                "mediaHeight" to 0,
                "deleted" to true
            )
        )
        if (isLatestMessage) batch.update(chatRef, "lastMessage", DELETED_MESSAGE_TEXT)
        batch.commit().await()
    }

    override suspend fun setBlocked(chatId: String, userId: String, blocked: Boolean): Result<Unit> =
        runCatchingResult {
            require(chatId.isNotBlank() && userId.isNotBlank()) { "Missing ids" }
            val value: Any = if (blocked) true else FieldValue.delete()
            chatsRef().document(chatId).update("blockedBy.$userId", value).await()
        }

    override suspend fun getSharedPhotos(chatId: String, limit: Int): Result<List<Message>> =
        runCatchingResult {
            chatsRef().document(chatId)
                .collection(MESSAGES_COLLECTION)
                .whereEqualTo("type", MESSAGE_TYPE_IMAGE)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
                .documents
                .mapNotNull { it.toMessage(chatId) }
                .filter { it.isImage }
        }

    /**
     * Writes the message and the chat summary in one batch, so the chat list can never
     * disagree with the conversation. The timestamp is set by the server, which keeps
     * ordering correct even when a phone's clock is wrong.
     */
    private suspend fun commitMessage(
        chatId: String,
        senderId: String,
        preview: String,
        fields: Map<String, Any>
    ) {
        require(chatId.isNotBlank() && senderId.isNotBlank()) { "Missing chat or sender" }
        val chatRef = chatsRef().document(chatId)
        val messageRef = chatRef.collection(MESSAGES_COLLECTION).document()

        val chatUpdates = mutableMapOf<String, Any>(
            "lastMessage" to preview,
            "lastMessageTimestamp" to FieldValue.serverTimestamp(),
            "lastMessageSenderId" to senderId,
            "unreadCounts.$senderId" to 0L
        )
        Chat.otherParticipantFromId(chatId, senderId)?.let { recipientId ->
            chatUpdates["unreadCounts.$recipientId"] = FieldValue.increment(1)
        }

        firestore.batch()
            .set(
                messageRef,
                fields + mapOf(
                    "senderId" to senderId,
                    "timestamp" to FieldValue.serverTimestamp()
                )
            )
            .update(chatRef, chatUpdates)
            .commit()
            .await()
    }

    override suspend fun markChatAsRead(chatId: String, userId: String): Result<Unit> =
        runCatchingResult {
            if (chatId.isBlank() || userId.isBlank()) return@runCatchingResult
            chatsRef().document(chatId).update(
                mapOf(
                    "unreadCounts.$userId" to 0L,
                    "lastReadAt.$userId" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    override suspend fun setTyping(chatId: String, uid: String, isTyping: Boolean): Result<Unit> =
        runCatchingResult {
            if (chatId.isBlank() || uid.isBlank()) return@runCatchingResult
            val value: Any = if (isTyping) FieldValue.serverTimestamp() else FieldValue.delete()
            chatsRef().document(chatId).update("typingUsers.$uid", value).await()
        }

    override suspend fun clearChatForUser(chatId: String, userId: String): Result<Unit> =
        runCatchingResult {
            if (chatId.isBlank() || userId.isBlank()) return@runCatchingResult
            chatsRef().document(chatId)
                .update("clearedAt.$userId", FieldValue.serverTimestamp())
                .await()
        }

    override suspend fun deleteChatForUser(chatId: String, userId: String): Result<Unit> =
        runCatchingResult {
            if (chatId.isBlank() || userId.isBlank()) return@runCatchingResult
            // One write, so the chat can't end up cleared but still listed (or the reverse).
            chatsRef().document(chatId).update(
                mapOf(
                    "clearedAt.$userId" to FieldValue.serverTimestamp(),
                    "hiddenAt.$userId" to FieldValue.serverTimestamp(),
                    "unreadCounts.$userId" to 0L
                )
            ).await()
        }

    override suspend fun prepareImage(imageBytes: ByteArray): Result<ImageAttachment> =
        runCatchingResult {
            withContext(dispatcherProvider.default) { compressImage(imageBytes) }
                ?: throw IllegalArgumentException("This image couldn't be read. Try a different one.")
        }

    private fun compressImage(bytes: ByteArray): ImageAttachment? {
        // Read only the dimensions first, then decode at a reduced size, so a large
        // camera photo is never fully loaded into memory.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= IMAGE_MAX_DIMENSION) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null

        val scale = minOf(1f, IMAGE_MAX_DIMENSION.toFloat() / maxOf(decoded.width, decoded.height))
        val rotation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).rotationDegrees
        }.getOrDefault(0)

        val bitmap = if (scale < 1f || rotation != 0) {
            val matrix = Matrix().apply {
                postScale(scale, scale)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }

        var quality = 75
        var jpeg: ByteArray
        do {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            jpeg = output.toByteArray()
            quality -= 10
        } while (jpeg.size > IMAGE_MAX_BYTES && quality >= 25)

        val attachment = if (jpeg.size > IMAGE_MAX_BYTES) {
            null
        } else {
            ImageAttachment(
                base64 = Base64.encodeToString(jpeg, Base64.NO_WRAP),
                width = bitmap.width,
                height = bitmap.height
            )
        }
        if (bitmap !== decoded) bitmap.recycle()
        decoded.recycle()
        return attachment
    }
}

/** Runs [block], turning any failure except coroutine cancellation into [Result.Error]. */
internal inline fun <T> runCatchingResult(block: () -> T): Result<T> =
    try {
        Result.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Error(e)
    }
