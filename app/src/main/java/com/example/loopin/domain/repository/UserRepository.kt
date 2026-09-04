package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun createOrUpdateUserProfile(user: User): Result<Unit>
    suspend fun getUserById(uid: String): Result<User?>
    fun observeUser(uid: String): Flow<User?>
    suspend fun findUserByEmail(email: String): Result<User?>
    suspend fun setOnlineStatus(uid: String, isOnline: Boolean): Result<Unit>
    suspend fun updateName(uid: String, name: String): Result<Unit>
    suspend fun setFcmToken(uid: String, token: String): Result<Unit>
    suspend fun isUsernameAvailable(username: String): Result<Boolean>
    suspend fun reserveUsername(uid: String, username: String): Result<Unit>
    suspend fun findUserByUsername(username: String): Result<User?>
    suspend fun changeUsername(uid: String, oldUsername: String?, newUsername: String): Result<Unit>
}
