package com.example.loopin.domain.model

const val MESSAGE_TYPE_TEXT = "text"
const val MESSAGE_TYPE_IMAGE = "image"
const val MAX_MESSAGE_LENGTH = 4000

data class Message(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val text: String = "",
    val timestamp: Long = 0L,
    val type: String = MESSAGE_TYPE_TEXT,
    /** Base64-encoded JPEG for image messages. */
    val mediaUrl: String = "",
    val mediaWidth: Int = 0,
    val mediaHeight: Int = 0,
    /** True while the message is only stored on this device and has not reached the server yet. */
    val isPending: Boolean = false,
    /** The message this one answers, if any. */
    val replyTo: ReplyInfo? = null,
    /** One emoji per person who reacted, keyed by their uid. */
    val reactions: Map<String, String> = emptyMap(),
    /** The sender removed this message for everyone; its content is gone. */
    val isDeleted: Boolean = false
) {
    val isImage: Boolean get() = type == MESSAGE_TYPE_IMAGE && mediaUrl.isNotBlank() && !isDeleted

    /** A one-line description, for reply quotes and previews. */
    fun snippet(): String = when {
        isDeleted -> DELETED_MESSAGE_TEXT
        type == MESSAGE_TYPE_IMAGE -> IMAGE_PREVIEW_TEXT
        else -> text.take(REPLY_SNIPPET_LENGTH)
    }
}

const val IMAGE_PREVIEW_TEXT = "\uD83D\uDCF7 Photo"
const val DELETED_MESSAGE_TEXT = "Message deleted"
const val REPLY_SNIPPET_LENGTH = 120

/** The emoji offered as quick reactions. */
val QUICK_REACTIONS = listOf("\uD83D\uDC4D", "\u2764\uFE0F", "\uD83D\uDE02", "\uD83D\uDE2E", "\uD83D\uDE22", "\uD83D\uDE4F")

/** What a reply shows of the message it answers. */
data class ReplyInfo(
    val messageId: String,
    val senderId: String,
    val text: String
)

/** A compressed image that is ready to be sent as a message. */
data class ImageAttachment(
    val base64: String,
    val width: Int,
    val height: Int
)

/** One page of older messages, ordered oldest to newest. */
data class MessagePage(
    val messages: List<Message>,
    /** True when the server confirmed there is nothing older than this page. */
    val reachedStart: Boolean
)
