package com.example.loopin.core.util

object AvatarUtils {
    fun initialsFor(name: String, fallback: String = "?"): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return fallback

        val parts = trimmed.split(" ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> fallback
        }
    }
}