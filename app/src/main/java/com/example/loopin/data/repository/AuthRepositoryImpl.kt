package com.example.loopin.data.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<Unit> = authCall {
        firebaseAuth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun signupWithEmail(email: String, password: String, name: String): Result<Unit> =
        authCall {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            result.user?.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(name).build()
            )?.await()
        }

    override suspend fun deleteCurrentUser(): Result<Unit> = authCall {
        firebaseAuth.currentUser?.delete()?.await()
    }

    override suspend fun logout(): Result<Unit> = authCall {
        firebaseAuth.signOut()
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = authCall {
        firebaseAuth.sendPasswordResetEmail(email).await()
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> = authCall {
        firebaseAuth.currentUser?.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(name).build()
        )?.await()
    }

    override fun getCurrentUser(): User? {
        val firebaseUser = firebaseAuth.currentUser ?: return null
        return User(
            uid = firebaseUser.uid,
            name = firebaseUser.displayName ?: "",
            email = firebaseUser.email ?: "",
            createdAt = firebaseUser.metadata?.creationTimestamp ?: 0L
        )
    }

    override suspend fun refreshEmailVerified(): Result<Boolean> =
        try {
            val user = firebaseAuth.currentUser ?: throw IllegalStateException("Not signed in")
            user.reload().await()
            Result.Success(firebaseAuth.currentUser?.isEmailVerified == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(Exception(e.toUserMessage(), e))
        }

    override suspend fun sendEmailVerification(): Result<Unit> = authCall {
        firebaseAuth.currentUser?.sendEmailVerification()?.await()
    }

    override suspend fun reauthenticate(password: String): Result<Unit> = authCall {
        val user = firebaseAuth.currentUser ?: throw IllegalStateException("Not signed in")
        val email = user.email ?: throw IllegalStateException("This account has no email address")
        user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        authCall {
            val user = firebaseAuth.currentUser ?: throw IllegalStateException("Not signed in")
            val email = user.email ?: throw IllegalStateException("This account has no email address")
            user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
            user.updatePassword(newPassword).await()
        }

    override fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null

    override fun observeAuthState(): Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(getCurrentUser()) }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    private inline fun authCall(block: () -> Unit): Result<Unit> =
        try {
            block()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(Exception(e.toUserMessage(), e))
        }

    /** Replaces Firebase's technical error text with something a user can act on. */
    private fun Exception.toUserMessage(): String = when (this) {
        is FirebaseAuthWeakPasswordException -> "Password is too weak — use at least 6 characters"
        is FirebaseAuthInvalidCredentialsException ->
            when (errorCode) {
                "ERROR_INVALID_EMAIL" -> "Invalid email format"
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    if (firebaseAuth.currentUser != null) "Incorrect password" else "Incorrect email or password"
                else -> "Incorrect email or password"
            }
        is FirebaseAuthInvalidUserException -> "No account found with this email"
        is FirebaseAuthUserCollisionException -> "An account already exists with this email"
        is FirebaseNetworkException -> "No internet connection. Check your network and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a bit and try again."
        else -> message ?: "Something went wrong. Please try again."
    }
}
