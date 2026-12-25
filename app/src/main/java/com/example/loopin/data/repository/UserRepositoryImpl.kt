package com.example.loopin.data.repository

import com.example.loopin.core.util.UsernameRules
import android.util.Log
import android.util.LruCache
import com.example.loopin.core.util.AvatarEncoder
import com.example.loopin.domain.model.MAX_ABOUT_LENGTH
import com.example.loopin.domain.model.MAX_NAME_LENGTH
import com.google.firebase.Timestamp
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import com.example.loopin.core.common.DispatcherProvider
import com.example.loopin.core.common.Result
import com.example.loopin.data.remote.toUser
import com.example.loopin.domain.model.User
import com.example.loopin.domain.repository.UserRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val TAG = "UserRepository"
private const val USERS_COLLECTION = "users"
private const val USERNAMES_COLLECTION = "usernames"
private const val PHOTOS_COLLECTION = "userPhotos"
private const val PHOTO_CACHE_ENTRIES = 64
private const val USERNAME_TAKEN = "Username already taken"

class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val dispatcherProvider: DispatcherProvider
) : UserRepository {

    private val recentUsers = ConcurrentHashMap<String, User>()
    private val photoCache = LruCache<String, Pair<Long, String>>(PHOTO_CACHE_ENTRIES)

    private val callbackExecutor = dispatcherProvider.default.asExecutor()

    private fun usersRef() = firestore.collection(USERS_COLLECTION)
    private fun usernamesRef() = firestore.collection(USERNAMES_COLLECTION)
    private fun photosRef() = firestore.collection(PHOTOS_COLLECTION)

    /**
     * Creates the profile or refreshes its name. The username is deliberately not written
     * here: it can only be set together with its reservation, in [reserveUsername].
     */
    override suspend fun createOrUpdateUserProfile(user: User): Result<Unit> = runCatchingResult {
        val fields = mutableMapOf<String, Any>("uid" to user.uid)
        if (user.name.isNotBlank()) fields["name"] = user.name.trim().take(MAX_NAME_LENGTH)
        // The same value every time, so re-saving it on each login changes nothing.
        if (user.createdAt > 0L) fields["createdAt"] = Timestamp(Date(user.createdAt))
        usersRef().document(user.uid).set(fields, SetOptions.merge()).await()
    }

    override suspend fun deleteUserProfile(uid: String): Result<Unit> = runCatchingResult {
        if (uid.isBlank()) return@runCatchingResult
        usersRef().document(uid).delete().await()
    }

    override suspend fun getUserById(uid: String): Result<User?> = runCatchingResult {
        if (uid.isBlank()) null else usersRef().document(uid).get().await().toUser()
    }

    override suspend fun getCachedUser(uid: String): User? {
        if (uid.isBlank()) return null
        return try {
            usersRef().document(uid).get(Source.CACHE).await().toUser()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    override fun observeUser(uid: String): Flow<User?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val subscription = usersRef().document(uid)
            .addSnapshotListener(callbackExecutor) { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "observeUser listener failed (${error.code})", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                val user = snapshot?.toUser()
                if (user != null) recentUsers[uid] = user
                trySend(user)
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun setOnlineStatus(uid: String, isOnline: Boolean): Result<Unit> =
        runCatchingResult {
            if (uid.isBlank()) return@runCatchingResult
            usersRef().document(uid).set(
                mapOf(
                    "isOnline" to isOnline,
                    "lastSeen" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }

    override suspend fun updateName(uid: String, name: String): Result<Unit> = runCatchingResult {
        usersRef().document(uid)
            .set(mapOf("name" to name.trim().take(MAX_NAME_LENGTH)), SetOptions.merge())
            .await()
    }

    override fun peekUser(uid: String): User? = recentUsers[uid]

    override suspend fun updateAbout(uid: String, about: String): Result<Unit> = runCatchingResult {
        usersRef().document(uid)
            .set(mapOf("about" to about.trim().take(MAX_ABOUT_LENGTH)), SetOptions.merge())
            .await()
    }

    // ── Profile photo ───────────────────────────────────────────────────────────────
    // The picture lives in its own document. The profile only carries a version number, so
    // the frequent presence updates on a profile don't re-download the picture every time.

    override suspend fun setProfilePhoto(uid: String, imageBytes: ByteArray): Result<Unit> =
        runCatchingResult {
            val base64 = withContext(dispatcherProvider.default) { AvatarEncoder.encode(imageBytes) }
                ?: throw IllegalArgumentException("This image couldn't be read. Try a different one.")
            val version = System.currentTimeMillis()
            firestore.batch()
                .set(photosRef().document(uid), mapOf("photo" to base64, "updatedAt" to version))
                .set(usersRef().document(uid), mapOf("photoVersion" to version), SetOptions.merge())
                .commit()
                .await()
            photoCache.put(uid, version to base64)
        }

    override suspend fun removeProfilePhoto(uid: String): Result<Unit> = runCatchingResult {
        firestore.batch()
            .delete(photosRef().document(uid))
            .set(usersRef().document(uid), mapOf("photoVersion" to 0L), SetOptions.merge())
            .commit()
            .await()
        photoCache.remove(uid)
    }

    override suspend fun getProfilePhoto(uid: String, version: Long): String? {
        if (uid.isBlank() || version <= 0L) return null
        photoCache.get(uid)?.let { (cachedVersion, photo) -> if (cachedVersion == version) return photo }

        val ref = photosRef().document(uid)
        return try {
            // The copy on disk is used when it is the wanted version; otherwise ask the server.
            val cached = runCatching { ref.get(Source.CACHE).await() }.getOrNull()
                ?.takeIf { it.exists() && it.getLong("updatedAt") == version }
            val snapshot = cached ?: ref.get().await()
            snapshot.getString("photo")?.takeIf { it.isNotBlank() }?.also {
                photoCache.put(uid, (snapshot.getLong("updatedAt") ?: version) to it)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't load profile photo", e)
            null
        }
    }

    override suspend fun deleteAccountData(uid: String, username: String): Result<Unit> =
        runCatchingResult {
            require(uid.isNotBlank()) { "Missing user" }
            val batch = firestore.batch()
                .delete(usersRef().document(uid))
                .delete(photosRef().document(uid))
            val lower = UsernameRules.normalize(username)
            if (UsernameRules.isValid(lower)) batch.delete(usernamesRef().document(lower))
            batch.commit().await()
            recentUsers.remove(uid)
            photoCache.remove(uid)
        }

    override suspend fun isUsernameAvailable(username: String): Result<Boolean> = runCatchingResult {
        val lower = username.trim().lowercase()
        UsernameRules.isValid(lower) && !usernamesRef().document(lower).get().await().exists()
    }

    override suspend fun reserveUsername(uid: String, username: String): Result<Unit> {
        val trimmed = username.trim()
        val lower = trimmed.lowercase()
        if (!UsernameRules.isValid(lower)) {
            return Result.Error(Exception("Invalid username format"))
        }

        return runUsernameTransaction {
            firestore.runTransaction { transaction ->
                val usernameRef = usernamesRef().document(lower)
                if (transaction.get(usernameRef).exists()) throw usernameTaken()
                transaction.set(usernameRef, mapOf("uid" to uid))
                transaction.set(
                    usersRef().document(uid),
                    mapOf("username" to trimmed),
                    SetOptions.merge()
                )
            }.await()
        }
    }

    override suspend fun findUserByUsername(username: String): Result<User?> = runCatchingResult {
        val lower = username.trim().lowercase()
        if (lower.isEmpty() || lower.contains('/')) return@runCatchingResult null
        val uid = usernamesRef().document(lower).get().await().getString("uid")
        if (uid.isNullOrBlank()) null else usersRef().document(uid).get().await().toUser()
    }

    override suspend fun changeUsername(
        uid: String,
        oldUsername: String?,
        newUsername: String
    ): Result<Unit> {
        val trimmedNew = newUsername.trim()
        val lowerNew = trimmedNew.lowercase()
        val lowerOld = oldUsername?.trim()?.lowercase()

        if (!UsernameRules.isValid(lowerNew)) {
            return Result.Error(Exception("Invalid username format"))
        }
        if (lowerNew == lowerOld) return Result.Success(Unit)

        return runUsernameTransaction {
            firestore.runTransaction { transaction ->
                val newUsernameRef = usernamesRef().document(lowerNew)
                if (transaction.get(newUsernameRef).exists()) throw usernameTaken()

                if (!lowerOld.isNullOrBlank()) {
                    transaction.delete(usernamesRef().document(lowerOld))
                }
                transaction.set(newUsernameRef, mapOf("uid" to uid))
                transaction.set(
                    usersRef().document(uid),
                    mapOf("username" to trimmedNew),
                    SetOptions.merge()
                )
            }.await()
        }
    }

    private fun usernameTaken() =
        FirebaseFirestoreException(USERNAME_TAKEN, FirebaseFirestoreException.Code.ABORTED)

    private inline fun runUsernameTransaction(block: () -> Unit): Result<Unit> =
        try {
            block()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.ABORTED) {
                Result.Error(Exception(USERNAME_TAKEN))
            } else {
                Result.Error(e)
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
}
