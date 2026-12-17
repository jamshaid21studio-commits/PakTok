package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.UserProfile
import com.example.data.model.UserVideo
import com.example.data.model.VideoComment
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PakTokRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing PakTok data.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeUserVideos(userId: String): Flow<List<UserVideo>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/videos"
        emitAll(
            db.collection("users").document(uid).collection("videos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserVideo::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeComments(userId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/comments"
        emitAll(
            db.collection("users").document(uid).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(
        userId: String,
        authDisplayName: String?,
        initialPhoneNumber: String? = null,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val resolvedPhone = initialPhoneNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?: auth.currentUser?.phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?: ""

            if (!snap.exists()) {
                val safeName = authDisplayName?.trim()?.takeIf { it.isNotEmpty() }?.take(48)
                    ?: resolvedPhone.takeIf { it.isNotEmpty() }?.take(20)
                    ?: "PakTok Creator"
                val handleBase = safeName.lowercase().replace(Regex("[^a-z0-9_]"), "").take(20)
                val safeHandle = "@" + (handleBase.ifEmpty { "creator_${uid.take(5).lowercase()}" })
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "phoneNumber" to resolvedPhone.take(20),
                    "bio" to "",
                    "paymentMethod" to "",
                    "paymentNumber" to "",
                    "coins" to 100L,
                    "totalEarned" to 0L,
                    "lastDailyClaimDay" to "",
                    "blueTickVerified" to true,
                    "followingCount" to 0L,
                    "followersCount" to 0L,
                    "likesCount" to 0L,
                    "privacyVideoVisibility" to "Sub Log",
                    "privacyComments" to "Sub Log",
                    "privacyDownloadAllowed" to true,
                    "privacyGiftsFrom" to "Sub Log",
                    "privacyMessagesFrom" to "Sub Log",
                    "privacyAccountPrivate" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val welcomeNotifRef = docRef.collection("notifications").document()
                val welcomeNotifPayload = mapOf(
                    "userId" to uid,
                    "notifType" to "WELCOME",
                    "title" to "PakTok me Khush Aamdeed!",
                    "message" to "Aap ko +100 Welcome Coins mile hain. '+' daba kar pehli video upload karein!",
                    "unread" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                val batch = db.batch()
                batch.set(docRef, payload)
                batch.set(welcomeNotifRef, welcomeNotifPayload)
                batch.commit().await()
            } else if (resolvedPhone.isNotEmpty() && snap.getString("phoneNumber").isNullOrBlank()) {
                docRef.update(
                    mapOf(
                        "phoneNumber" to resolvedPhone.take(20),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAccountDetails(
        userId: String,
        displayName: String,
        username: String,
        phoneNumber: String,
        bio: String,
        paymentMethod: String,
        paymentNumber: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanName = displayName.trim().ifEmpty { "PakTok Creator" }.take(50)
            val fallbackHandle = "@creator_${uid.take(5).lowercase()}"
            val cleanHandle = username.trim().let {
                if (it.isEmpty()) fallbackHandle else if (it.startsWith("@")) it else "@$it"
            }.take(32)
            val cleanPhone = phoneNumber.trim().take(20)
            val cleanBio = bio.trim().take(200)
            val cleanMethod = if (paymentMethod in setOf("", "JazzCash", "Easypaisa", "Bank Account")) {
                paymentMethod
            } else "JazzCash"
            val cleanNumber = paymentNumber.trim().take(20)

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "phoneNumber" to cleanPhone,
                    "bio" to cleanBio,
                    "paymentMethod" to cleanMethod,
                    "paymentNumber" to cleanNumber,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrivacySettings(
        userId: String,
        videoVisibility: String,
        comments: String,
        downloadAllowed: Boolean,
        giftsFrom: String,
        messagesFrom: String,
        accountPrivate: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid).update(
                mapOf(
                    "privacyVideoVisibility" to videoVisibility,
                    "privacyComments" to comments,
                    "privacyDownloadAllowed" to downloadAllowed,
                    "privacyGiftsFrom" to giftsFrom,
                    "privacyMessagesFrom" to messagesFrom,
                    "privacyAccountPrivate" to accountPrivate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWalletAndRecordTransaction(
        userId: String,
        newCoins: Long,
        newTotalEarned: Long,
        txType: String,
        deltaCoins: Long,
        description: String,
        lastDailyClaimDay: String? = null,
        newFollowingCount: Long? = null,
        newLikesCount: Long? = null,
        notificationTitle: String? = null,
        notificationType: String = "WALLET",
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(newCoins >= 0L) { "Coins cannot be negative." }
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            val userUpdates = mutableMapOf<String, Any>(
                "coins" to newCoins,
                "totalEarned" to newTotalEarned,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (lastDailyClaimDay != null) {
                userUpdates["lastDailyClaimDay"] = lastDailyClaimDay.take(16)
            }
            if (newFollowingCount != null) {
                userUpdates["followingCount"] = newFollowingCount.coerceAtLeast(0L)
            }
            if (newLikesCount != null) {
                userUpdates["likesCount"] = newLikesCount.coerceAtLeast(0L)
            }
            val txPayload = mapOf(
                "userId" to uid,
                "txType" to txType,
                "amountCoins" to deltaCoins,
                "description" to description.take(140),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.update(userRef, userUpdates)
            batch.set(txRef, txPayload)
            if (!notificationTitle.isNullOrBlank()) {
                val notifRef = userRef.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "notifType" to notificationType,
                        "title" to notificationTitle.take(80),
                        "message" to description.take(200),
                        "unread" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadVideo(
        userId: String,
        title: String,
        hashtags: String,
        soundLabel: String,
        creatorHandle: String,
        videoUri: String,
        currentCoins: Long,
        currentTotalEarned: Long,
    ): Result<String> {
        val path = "users/$userId/videos"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            val videoRef = userRef.collection("videos").document()
            val txRef = userRef.collection("transactions").document()
            val notifRef = userRef.collection("notifications").document()
            val cleanTitle = title.trim().ifEmpty { "Meri Nayi Video" }.take(120)
            val cleanTags = hashtags.trim().ifEmpty { "#viral #fyp" }.take(120)
            val cleanSound = soundLabel.trim().ifEmpty { "Original Awaz (Apni)" }.take(100)
            val cleanHandle = creatorHandle.trim().ifEmpty { "@creator_${uid.take(5).lowercase()}" }.take(40)
            val cleanUri = videoUri.trim().take(500)
            require(cleanUri.isNotEmpty()) { "Video URI cannot be empty." }

            val videoPayload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "hashtags" to cleanTags,
                "soundLabel" to cleanSound,
                "creatorHandle" to cleanHandle,
                "videoUri" to cleanUri,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "likedByMe" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val txPayload = mapOf(
                "userId" to uid,
                "txType" to "UPLOAD_BONUS",
                "amountCoins" to 20L,
                "description" to "Video upload bonus: $cleanTitle".take(140),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val notifPayload = mapOf(
                "userId" to uid,
                "notifType" to "UPLOAD",
                "title" to "Video Published!",
                "message" to "$cleanTitle upload ho gayi (+20 Coins bonus)".take(200),
                "unread" to true,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(videoRef, videoPayload)
            batch.update(
                userRef,
                mapOf(
                    "coins" to (currentCoins + 20L),
                    "totalEarned" to (currentTotalEarned + 20L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txRef, txPayload)
            batch.set(notifRef, notifPayload)
            batch.commit().await()
            Result.success(videoRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserVideoCounts(
        userId: String,
        videoId: String,
        likesCount: Long,
        commentsCount: Long,
        likedByMe: Boolean,
    ): Result<Unit> {
        val path = "users/$userId/videos/$videoId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid)
                .collection("videos").document(videoId)
                .update(
                    mapOf(
                        "likesCount" to likesCount.coerceAtLeast(0L),
                        "commentsCount" to commentsCount.coerceAtLeast(0L),
                        "likedByMe" to likedByMe,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        userId: String,
        videoId: String,
        authorHandle: String,
        text: String,
    ): Result<Unit> {
        val path = "users/$userId/comments"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment text cannot be empty." }
            val commentRef = db.collection("users").document(uid)
                .collection("comments").document()
            commentRef.set(
                mapOf(
                    "userId" to uid,
                    "videoId" to videoId.take(128),
                    "authorHandle" to authorHandle.trim().ifEmpty { "@creator" }.take(40),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> {
        if (unreadIds.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/notifications"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val batch = db.batch()
            val notifCollection = db.collection("users").document(uid).collection("notifications")
            unreadIds.take(50).forEach { id ->
                batch.update(notifCollection.document(id), mapOf("unread" to false))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
