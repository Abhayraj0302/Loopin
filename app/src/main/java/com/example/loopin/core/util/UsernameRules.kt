package com.example.loopin.core.util

/** The one definition of what a valid @username looks like; the Firestore rules enforce the same pattern. */
object UsernameRules {
    private val PATTERN = "^[a-z0-9][a-z0-9._]{2,19}$".toRegex()

    const val FORMAT_HINT =
        "Use 3–20 characters: letters, numbers, dots or underscores, starting with a letter or number"

    /** The form a username is reserved and looked up under. */
    fun normalize(username: String): String = username.trim().lowercase()

    fun isValid(username: String): Boolean = normalize(username).matches(PATTERN)
}
