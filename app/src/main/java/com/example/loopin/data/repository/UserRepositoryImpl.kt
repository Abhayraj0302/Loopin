package com.example.loopin.data.repository

import com.example.loopin.core.common.Result
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val USERS_COLLECTION = "users"

class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserRepository {

    private fun usersRef() = firestore.collection(USERS_COLLECTION)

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
}