package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun createOrUpdateUserProfile(user: User): Result<Unit>
    suspend fun deleteUserProfile(uid: String): Result<Unit>
    suspend fun getUserById(uid: String): Result<User?>

    /** The profile as last seen on this device, without touching the network; null if never loaded. */
    suspend fun getCachedUser(uid: String): User?
    fun observeUser(uid: String): Flow<User?>
    suspend fun setOnlineStatus(uid: String, isOnline: Boolean): Result<Unit>
    suspend fun updateName(uid: String, name: String): Result<Unit>

    /** The profile as last delivered to this process, with no I/O at all; null if not seen yet. */
    fun peekUser(uid: String): User?

    suspend fun updateAbout(uid: String, about: String): Result<Unit>

    /** Downscales a picked image to a small square avatar and saves it as the profile photo. */
    suspend fun setProfilePhoto(uid: String, imageBytes: ByteArray): Result<Unit>
    suspend fun removeProfilePhoto(uid: String): Result<Unit>

    /** The Base64 JPEG for [uid]'s photo at [version], or null if it can't be loaded. */
    suspend fun getProfilePhoto(uid: String, version: Long): String?

    /** Deletes the profile, its photo and its username reservation. */
    suspend fun deleteAccountData(uid: String, username: String): Result<Unit>
    suspend fun isUsernameAvailable(username: String): Result<Boolean>
    suspend fun reserveUsername(uid: String, username: String): Result<Unit>
    suspend fun findUserByUsername(username: String): Result<User?>
    suspend fun changeUsername(uid: String, oldUsername: String?, newUsername: String): Result<Unit>
}
