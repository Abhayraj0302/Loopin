package com.example.loopin.data.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val USERS_COLLECTION = "users"
private const val USERNAMES_COLLECTION = "usernames"
private val USERNAME_REGEX = "^[a-z0-9][a-z0-9._]{2,19}$".toRegex()

class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserRepository {

    private fun usersRef() = firestore.collection(USERS_COLLECTION)
    private fun usernamesRef() = firestore.collection(USERNAMES_COLLECTION)

    override suspend fun createOrUpdateUserProfile(user: User): Result<Unit> {
        return try {
            val normalizedUser = user.copy(email = user.email.trim().lowercase())
            val docRef = usersRef().document(normalizedUser.uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "uid" to normalizedUser.uid,
                    "email" to normalizedUser.email
                )
                val existingName = existing.getString("name")
                if (normalizedUser.name.isNotBlank()) {
                    updateMap["name"] = normalizedUser.name
                } else if (!existingName.isNullOrBlank()) {
                    updateMap["name"] = existingName
                }
                docRef.set(updateMap, com.google.firebase.firestore.SetOptions.merge()).await()
            } else {
                docRef.set(normalizedUser).await()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getUserById(uid: String): Result<User?> {
        return try {
            if (uid.isBlank()) return Result.Success(null)
            val snapshot = usersRef().document(uid).get().await()
            Result.Success(snapshot.toObject(User::class.java))
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override fun observeUser(uid: String): Flow<User?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val subscription = usersRef().document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(User::class.java))
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun findUserByEmail(email: String): Result<User?> {
        return try {
            val query = usersRef()
                .whereEqualTo("email", email.trim().lowercase())
                .limit(1)
                .get()
                .await()
            val user = query.documents.firstOrNull()?.toObject(User::class.java)
            Result.Success(user)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun setOnlineStatus(uid: String, isOnline: Boolean): Result<Unit> {
        return try {
            if (uid.isBlank()) return Result.Success(Unit)
            usersRef().document(uid).set(
                mapOf(
                    "isOnline" to isOnline,
                    "lastSeen" to System.currentTimeMillis()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun updateName(uid: String, name: String): Result<Unit> {
        return try {
            usersRef().document(uid).set(
                mapOf("name" to name),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun setFcmToken(uid: String, token: String): Result<Unit> {
        return try {
            if (uid.isBlank()) return Result.Success(Unit)
            usersRef().document(uid).set(
                mapOf("fcmToken" to token),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun isUsernameAvailable(username: String): Result<Boolean> {
        return try {
            val lower = username.trim().lowercase()
            if (!lower.matches(USERNAME_REGEX)) return Result.Success(false)
            val exists = usernamesRef().document(lower).get().await().exists()
            Result.Success(!exists)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun reserveUsername(uid: String, username: String): Result<Unit> {
        val trimmed = username.trim()
        val lower = trimmed.lowercase()
        if (!lower.matches(USERNAME_REGEX)) {
            return Result.Error(Exception("Invalid username format"))
        }

        return try {
            firestore.runTransaction { transaction ->
                val usernameRef = usernamesRef().document(lower)
                if (transaction.get(usernameRef).exists()) {
                    throw FirebaseFirestoreException(
                        "Username already taken",
                        FirebaseFirestoreException.Code.ABORTED
                    )
                }
                transaction.set(usernameRef, mapOf("uid" to uid))
                transaction.update(usersRef().document(uid), "username", trimmed)
            }.await()
            Result.Success(Unit)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.ABORTED) {
                Result.Error(Exception("Username already taken"))
            } else {
                Result.Error(e)
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun findUserByUsername(username: String): Result<User?> {
        return try {
            val lower = username.trim().lowercase()
            val usernameDoc = usernamesRef().document(lower).get().await()
            if (!usernameDoc.exists()) return Result.Success(null)
            val uid = usernameDoc.getString("uid") ?: return Result.Success(null)
            getUserById(uid)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun changeUsername(
        uid: String,
        oldUsername: String?,
        newUsername: String
    ): Result<Unit> {
        val trimmedNew = newUsername.trim()
        val lowerNew = trimmedNew.lowercase()
        val lowerOld = oldUsername?.trim()?.lowercase()

        if (!lowerNew.matches(USERNAME_REGEX)) {
            return Result.Error(Exception("Invalid username format"))
        }
        if (lowerNew == lowerOld) return Result.Success(Unit)

        return try {
            firestore.runTransaction { transaction ->
                val newUsernameRef = usernamesRef().document(lowerNew)
                if (transaction.get(newUsernameRef).exists()) {
                    throw FirebaseFirestoreException(
                        "Username already taken",
                        FirebaseFirestoreException.Code.ABORTED
                    )
                }

                if (!lowerOld.isNullOrBlank()) {
                    transaction.delete(usernamesRef().document(lowerOld))
                }
                transaction.set(newUsernameRef, mapOf("uid" to uid))
                transaction.update(usersRef().document(uid), "username", trimmedNew)
            }.await()
            Result.Success(Unit)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.ABORTED) {
                Result.Error(Exception("Username already taken"))
            } else {
                Result.Error(e)
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
}