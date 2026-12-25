package com.example.loopin.domain.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun signupWithEmail(email: String, password: String, name: String): Result<Unit>
    suspend fun deleteCurrentUser(): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun updateDisplayName(name: String): Result<Unit>
    fun getCurrentUser(): User?

    /** Re-reads the account from the server and reports whether its email address is verified. */
    suspend fun refreshEmailVerified(): Result<Boolean>
    suspend fun sendEmailVerification(): Result<Unit>

    /** Confirms the current password, as Firebase requires before sensitive changes. */
    suspend fun reauthenticate(password: String): Result<Unit>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
    fun isUserLoggedIn(): Boolean
    fun observeAuthState(): Flow<User?>
}