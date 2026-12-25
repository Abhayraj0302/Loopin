package com.example.loopin.domain.model

/** How often a foregrounded client refreshes its presence. */
const val PRESENCE_HEARTBEAT_MILLIS = 2 * 60 * 1000L

/** A user whose last heartbeat is older than this is treated as offline, whatever the stored flag says. */
const val PRESENCE_STALE_MILLIS = 5 * 60 * 1000L

data class User(
    val uid: String = "",
    val name: String = "",
    /** Only filled in for the signed-in user, from Firebase Auth. Never stored in Firestore. */
    val email: String = "",
    val username: String = "",
    /** A short line the user wrote about themselves. */
    val about: String = "",
    /** When the profile photo last changed; 0 when there is none. The photo itself is stored separately. */
    val photoVersion: Long = 0L,
    /** When the account was created; 0 if unknown. */
    val createdAt: Long = 0L,
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L
) {
    val hasPhoto: Boolean get() = photoVersion > 0L

    /** The best thing to call this person on screen. */
    val displayName: String
        get() = name.ifBlank { if (username.isNotBlank()) "@$username" else "LoopIn user" }

    /**
     * True only while the user's heartbeat is fresh, so someone whose app was killed
     * or lost its connection stops showing as online.
     */
    fun isActive(now: Long = System.currentTimeMillis()): Boolean =
        isOnline && now - lastSeen < PRESENCE_STALE_MILLIS
}

const val MAX_NAME_LENGTH = 60
const val MAX_ABOUT_LENGTH = 150
