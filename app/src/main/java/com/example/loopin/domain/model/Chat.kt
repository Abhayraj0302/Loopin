package com.example.loopin.domain.model

data class Chat(
    val id: String = "",
    val participants: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageTimestamp: Long = 0L,
    val lastMessageSenderId: String = "",
    val unreadCounts: Map<String, Long> = emptyMap(),
    val typingUsers: Map<String, Long> = emptyMap(),
    val clearedAt: Map<String, Long> = emptyMap(),
    val hiddenAt: Map<String, Long> = emptyMap(),
    val lastReadAt: Map<String, Long> = emptyMap(),
    /** The participants who have blocked this chat. While anyone has, nobody can send. */
    val blockedBy: Set<String> = emptySet()
) {
    val isBlocked: Boolean get() = blockedBy.isNotEmpty()

    fun otherParticipant(currentUserId: String): String =
        participants.firstOrNull { it != currentUserId } ?: ""

    fun unreadFor(userId: String): Int =
        (unreadCounts[userId] ?: 0L).toInt()

    fun clearedAtFor(userId: String): Long =
        clearedAt[userId] ?: 0L

    fun hiddenAtFor(userId: String): Long =
        hiddenAt[userId] ?: 0L

    fun lastReadAtFor(userId: String): Long =
        lastReadAt[userId] ?: 0L

    /** When [uid] last reported typing, or null if they are not typing. */
    fun typingAt(uid: String): Long? = typingUsers[uid]

    companion object {
        /** Chat ids are the two participant uids, sorted and joined with an underscore. */
        fun idFor(uidA: String, uidB: String): String =
            listOf(uidA, uidB).sorted().joinToString("_")

        fun otherParticipantFromId(chatId: String, currentUserId: String): String? =
            chatId.split("_").firstOrNull { it.isNotBlank() && it != currentUserId }
    }
}
