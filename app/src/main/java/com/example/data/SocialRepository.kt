package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun isAdminUser(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("brijlalkushwaha629@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observePrivateInfo(userId: String): Flow<UserPrivateInfo?> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        emitAll(
            db.collection("users").document(userId).collection("private").document("info")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                    if (isPureCancel) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, "users/$userId/private/info")
                    }
                    throw error
                }
        )
    }

    fun observeActiveUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("suspended", false)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.followersCount }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "users")
                }
                throw error
            }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.username }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "users")
                }
                throw error
            }

    fun observeFollowingIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "users/$userId/following")
                }
                throw error
            }

    fun observeSavedPostIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("saved")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "users/$userId/saved")
                }
                throw error
            }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUserItem>> =
        db.collection("users").document(userId).collection("blocked")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BlockedUserItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "users/$userId/blocked")
                }
                throw error
            }

    fun observeNotifications(userId: String): Flow<List<NotificationEntry>> =
        db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NotificationEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "users/$userId/notifications")
                }
                throw error
            }

    fun observeReportsForAdmin(): Flow<List<ReportItem>> =
        db.collection("reports")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "reports")
                }
                throw error
            }

    suspend fun getUserProfile(userId: String): UserProfile? = try {
        db.collection("users").document(userId).get().await()
            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/$userId")
        null
    }

    suspend fun createOrCompleteProfile(
        username: String,
        displayName: String,
        bio: String,
        website: String,
        phone: String,
        avatarData: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        require(cleanUsername.length >= 3) { "Username must be at least 3 characters." }
        val cleanDisplay = displayName.trim().ifBlank { cleanUsername }.take(50)

        val profileRef = db.collection("users").document(uid)
        val existingSnap = profileRef.get().await()

        if (!existingSnap.exists()) {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "bio" to bio.trim().take(200),
                "website" to website.trim().take(200),
                "privateAccount" to false,
                "verified" to false,
                "suspended" to false,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "online" to true,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarData.isNotBlank()) payload["avatarData"] = avatarData
            profileRef.set(payload).await()
        } else {
            val updates = mutableMapOf<String, Any>(
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "bio" to bio.trim().take(200),
                "website" to website.trim().take(200),
                "online" to true,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarData.isNotBlank()) updates["avatarData"] = avatarData
            profileRef.update(updates).await()
        }

        val privateRef = profileRef.collection("private").document("info")
        val privateExists = privateRef.get().await().exists()
        val email = auth.currentUser?.email.orEmpty().take(120)
        val cleanPhone = phone.trim().ifBlank { auth.currentUser?.phoneNumber.orEmpty() }.take(30)
        if (!privateExists) {
            val privPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "darkMode" to true,
                "notifyLikes" to true,
                "notifyComments" to true,
                "notifyFollows" to true,
                "notifyMessages" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) privPayload["email"] = email
            if (cleanPhone.isNotBlank()) privPayload["phone"] = cleanPhone
            privateRef.set(privPayload).await()
        } else {
            val privUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) privUpdates["email"] = email
            if (cleanPhone.isNotBlank()) privUpdates["phone"] = cleanPhone
            privateRef.update(privUpdates).await()
        }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid ?: "unknown"}")
        Result.failure(e)
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        website: String,
        privateAccount: Boolean,
        avatarData: String?
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        require(cleanUsername.length >= 3) { "Username must be at least 3 characters." }
        val updates = mutableMapOf<String, Any>(
            "username" to cleanUsername,
            "displayName" to displayName.trim().ifBlank { cleanUsername }.take(50),
            "bio" to bio.trim().take(200),
            "website" to website.trim().take(200),
            "privateAccount" to privateAccount,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!avatarData.isNullOrBlank()) {
            updates["avatarData"] = avatarData
        }
        db.collection("users").document(uid).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun updatePrivacyAndNotifications(
        darkMode: Boolean,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean,
        phone: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "darkMode" to darkMode,
            "notifyLikes" to notifyLikes,
            "notifyComments" to notifyComments,
            "notifyFollows" to notifyFollows,
            "notifyMessages" to notifyMessages,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (phone.isNotBlank()) updates["phone"] = phone.trim().take(30)
        db.collection("users").document(uid).collection("private").document("info")
            .update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/private/info")
        Result.failure(e)
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val ref = db.collection("users").document(uid)
        if (ref.get().await().exists()) {
            ref.update(
                mapOf(
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleFollow(
        myProfile: UserProfile,
        targetUser: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val targetUid = targetUser.userId
        require(targetUid.isNotBlank() && targetUid != uid) { "Invalid follow target." }

        val myFollowingRef = db.collection("users").document(uid).collection("following").document(targetUid)
        val targetFollowerRef = db.collection("users").document(targetUid).collection("followers").document(uid)
        val myProfileRef = db.collection("users").document(uid)
        val targetProfileRef = db.collection("users").document(targetUid)

        if (currentlyFollowing) {
            myFollowingRef.delete().await()
            targetFollowerRef.delete().await()
            val newFollowing = (myProfile.followingCount - 1L).coerceAtLeast(0L)
            myProfileRef.update(mapOf("followingCount" to newFollowing, "updatedAt" to FieldValue.serverTimestamp())).await()
            val targetSnap = targetProfileRef.get().await()
            val currentTargetFollowers = targetSnap.getLong("followersCount") ?: 0L
            if (currentTargetFollowers > 0) {
                targetProfileRef.update(
                    mapOf("followersCount" to (currentTargetFollowers - 1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        } else {
            myFollowingRef.set(
                mapOf(
                    "userId" to uid,
                    "targetUserId" to targetUid,
                    "targetUsername" to targetUser.username.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            targetFollowerRef.set(
                mapOf(
                    "userId" to targetUid,
                    "followerUserId" to uid,
                    "followerUsername" to myProfile.username.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            myProfileRef.update(
                mapOf("followingCount" to (myProfile.followingCount + 1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val targetSnap = targetProfileRef.get().await()
            val currentTargetFollowers = targetSnap.getLong("followersCount") ?: 0L
            targetProfileRef.update(
                mapOf("followersCount" to (currentTargetFollowers + 1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            sendNotification(
                recipientId = targetUid,
                actor = myProfile,
                type = if (targetUser.privateAccount) "FOLLOW_REQUEST" else "FOLLOW",
                targetId = uid,
                message = if (targetUser.privateAccount) "@${myProfile.username} requested to follow you"
                else "@${myProfile.username} started following you"
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/following")
        Result.failure(e)
    }

    suspend fun toggleSavePost(postId: String, currentlySaved: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("saved").document(postId)
        if (currentlySaved) {
            ref.delete().await()
        } else {
            ref.set(mapOf("postId" to postId, "createdAt" to FieldValue.serverTimestamp())).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/saved/$postId")
        Result.failure(e)
    }

    suspend fun blockUser(targetUid: String, targetUsername: String): Result<Unit> = try {
        val uid = requireUserId()
        require(targetUid != uid)
        db.collection("users").document(uid).collection("blocked").document(targetUid)
            .set(
                mapOf(
                    "blockedUserId" to targetUid,
                    "blockedUsername" to targetUsername.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/blocked/$targetUid")
        Result.failure(e)
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("blocked").document(targetUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/blocked/$targetUid")
        Result.failure(e)
    }

    suspend fun sendNotification(
        recipientId: String,
        actor: UserProfile,
        type: String,
        targetId: String,
        message: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (recipientId == uid || recipientId.isBlank()) return Result.success(Unit)
        val docRef = db.collection("users").document(recipientId).collection("notifications").document()
        val payload = mutableMapOf<String, Any>(
            "recipientId" to recipientId,
            "actorId" to uid,
            "actorUsername" to actor.username.ifBlank { "luma_user" }.take(30),
            "type" to type,
            "message" to message.take(200),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (actor.avatarData.isNotBlank()) payload["actorAvatarData"] = actor.avatarData
        if (targetId.isNotBlank()) payload["targetId"] = targetId.take(128)
        docRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$recipientId/notifications")
        Result.failure(e)
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("notifications").document(notifId)
            .update("read", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun submitReport(
        reporter: UserProfile,
        targetType: String,
        targetId: String,
        targetSummary: String,
        reason: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = db.collection("reports").document()
        docRef.set(
            mapOf(
                "reporterId" to uid,
                "reporterUsername" to reporter.username.ifBlank { "user" }.take(30),
                "targetType" to targetType,
                "targetId" to targetId.take(128),
                "targetSummary" to targetSummary.take(200),
                "reason" to reason.trim().ifBlank { "Inappropriate content" }.take(200),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "reports")
        Result.failure(e)
    }

    suspend fun adminToggleUserSuspension(targetUid: String, suspended: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(targetUid)
            .update(mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun adminToggleUserVerified(targetUid: String, verified: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(targetUid)
            .update(mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String): Result<Unit> = try {
        requireUserId()
        db.collection("reports").document(reportId)
            .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
        Result.failure(e)
    }

    suspend fun deleteAccountData(): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("private").document("info").delete().await()
        db.collection("users").document(uid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }
}
