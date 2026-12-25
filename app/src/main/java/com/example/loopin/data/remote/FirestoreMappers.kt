package com.example.loopin.data.remote

import com.example.loopin.domain.model.Chat
import com.example.loopin.domain.model.MESSAGE_TYPE_TEXT
import com.example.loopin.domain.model.Message
import com.example.loopin.domain.model.ReplyInfo
import com.example.loopin.domain.model.User
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import java.util.Date

// Documents are mapped by hand rather than with toObject(): it keeps the models free of
// reflection (so R8 can't break them) and lets time fields be either a server Timestamp
// or the plain millisecond number that older documents used.

private fun Any?.toMillis(): Long = when (this) {
    is Timestamp -> toDate().time
    is Date -> time
    is Number -> toLong()
    else -> 0L
}

private fun Any?.toMillisMap(): Map<String, Long> {
    val map = this as? Map<*, *> ?: return emptyMap()
    val result = HashMap<String, Long>(map.size)
    for ((key, value) in map) {
        if (key is String && value != null) result[key] = value.toMillis()
    }
    return result
}

private fun Any?.toLongMap(): Map<String, Long> {
    val map = this as? Map<*, *> ?: return emptyMap()
    val result = HashMap<String, Long>(map.size)
    for ((key, value) in map) {
        if (key is String && value is Number) result[key] = value.toLong()
    }
    return result
}

private fun DocumentSnapshot.dataOrNull(): Map<String, Any?>? =
    if (exists()) getData(ServerTimestampBehavior.ESTIMATE) else null

internal fun DocumentSnapshot.toUser(): User? {
    val data = dataOrNull() ?: return null
    return User(
        uid = id,
        name = data["name"] as? String ?: "",
        username = data["username"] as? String ?: "",
        about = data["about"] as? String ?: "",
        photoVersion = data["photoVersion"].toMillis(),
        createdAt = data["createdAt"].toMillis(),
        isOnline = data["isOnline"] as? Boolean ?: false,
        lastSeen = data["lastSeen"].toMillis()
    )
}

internal fun DocumentSnapshot.toChat(): Chat? {
    val data = dataOrNull() ?: return null
    return Chat(
        id = id,
        participants = (data["participants"] as? List<*>)?.filterIsInstance<String>().orEmpty(),
        lastMessage = data["lastMessage"] as? String ?: "",
        lastMessageTimestamp = data["lastMessageTimestamp"].toMillis(),
        lastMessageSenderId = data["lastMessageSenderId"] as? String ?: "",
        unreadCounts = data["unreadCounts"].toLongMap(),
        typingUsers = data["typingUsers"].toMillisMap(),
        clearedAt = data["clearedAt"].toMillisMap(),
        hiddenAt = data["hiddenAt"].toMillisMap(),
        lastReadAt = data["lastReadAt"].toMillisMap(),
        blockedBy = (data["blockedBy"] as? Map<*, *>)
            ?.filterValues { it == true }
            ?.keys
            ?.filterIsInstance<String>()
            ?.toSet()
            .orEmpty()
    )
}

internal fun DocumentSnapshot.toMessage(chatId: String): Message? {
    val data = dataOrNull() ?: return null
    val senderId = data["senderId"] as? String ?: return null
    return Message(
        id = id,
        chatId = chatId,
        senderId = senderId,
        text = data["text"] as? String ?: "",
        timestamp = data["timestamp"].toMillis(),
        type = data["type"] as? String ?: MESSAGE_TYPE_TEXT,
        mediaUrl = data["mediaUrl"] as? String ?: "",
        mediaWidth = (data["mediaWidth"] as? Number)?.toInt() ?: 0,
        mediaHeight = (data["mediaHeight"] as? Number)?.toInt() ?: 0,
        isPending = metadata.hasPendingWrites(),
        replyTo = (data["replyToId"] as? String)?.takeIf { it.isNotBlank() }?.let { replyId ->
            ReplyInfo(
                messageId = replyId,
                senderId = data["replyToSenderId"] as? String ?: "",
                text = data["replyToText"] as? String ?: ""
            )
        },
        reactions = (data["reactions"] as? Map<*, *>)
            ?.mapNotNull { (uid, emoji) -> if (uid is String && emoji is String) uid to emoji else null }
            ?.toMap()
            .orEmpty(),
        isDeleted = data["deleted"] as? Boolean ?: false
    )
}
