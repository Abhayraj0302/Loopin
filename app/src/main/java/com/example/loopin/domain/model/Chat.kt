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
    val hiddenAt: Map<String, Long> = emptyMap()
) {
    fun otherParticipant(currentUserId: String): String =
        participants.firstOrNull { it != currentUserId } ?: ""

    fun unreadFor(userId: String): Int =
        (unreadCounts[userId] ?: 0L).toInt()

    fun clearedAtFor(userId: String): Long =
        clearedAt[userId] ?: 0L

    fun hiddenAtFor(userId: String): Long =
        hiddenAt[userId] ?: 0L

    fun isTyping(uid: String, withinMillis: Long = 5000L): Boolean {
        val ts = typingUsers[uid] ?: return false
        return System.currentTimeMillis() - ts < withinMillis
    }
}
