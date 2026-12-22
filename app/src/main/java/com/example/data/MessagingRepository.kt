package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val socialRepository: SocialRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        socialRepository = SocialRepository(context)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before messaging.")

    fun observeConversations(userId: String): Flow<List<ConversationItem>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ConversationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "conversations")
                }
                throw error
            }

    fun observeMessages(conversationId: String, userId: String): Flow<List<MessageItem>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MessageItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.LIST, "conversations/$conversationId/messages")
                }
                throw error
            }

    suspend fun getOrCreateConversation(
        me: UserProfile,
        other: UserProfile
    ): Result<String> = try {
        val uid = requireUserId()
        val otherUid = other.userId
        require(otherUid.isNotBlank() && otherUid != uid) { "Select another creator to message." }
        val convId = MediaUtils.deterministicConversationId(uid, otherUid)
        val convRef = db.collection("conversations").document(convId)
        val exists = convRef.get().await().exists()
        if (!exists) {
            val pair = listOf(uid, otherUid).sorted()
            val avatars = mutableMapOf<String, String>()
            if (me.avatarData.isNotBlank()) avatars[uid] = me.avatarData
            if (other.avatarData.isNotBlank()) avatars[otherUid] = other.avatarData

            val payload = mutableMapOf<String, Any>(
                "memberUids" to pair,
                "memberNames" to mapOf(uid to me.username, otherUid to other.username),
                "lastMessageText" to "",
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to mapOf(uid to 0L, otherUid to 0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatars.isNotEmpty()) payload["memberAvatars"] = avatars
            convRef.set(payload).await()
        }
        Result.success(convId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "conversations")
        Result.failure(e)
    }

    suspend fun sendMessage(
        conversationId: String,
        me: UserProfile,
        otherUserId: String,
        otherUsername: String,
        otherAvatarData: String,
        text: String,
        mediaType: String = "TEXT",
        mediaData: String = ""
    ): Result<Unit> = try {
        val uid = requireUserId()
        val pair = listOf(uid, otherUserId).sorted()
        val convRef = db.collection("conversations").document(conversationId)
        val existingSnap = convRef.get().await()
        val avatars = mutableMapOf<String, String>()
        if (me.avatarData.isNotBlank()) avatars[uid] = me.avatarData
        if (otherAvatarData.isNotBlank()) avatars[otherUserId] = otherAvatarData

        val preview = when (mediaType) {
            "IMAGE" -> if (text.isNotBlank()) text.take(100) else "Sent a photo"
            "VIDEO" -> if (text.isNotBlank()) text.take(100) else "Sent a video"
            "STORY_REPLY" -> "Replied to story: ${text.take(80)}"
            else -> text.trim().take(300)
        }

        if (!existingSnap.exists()) {
            val payload = mutableMapOf<String, Any>(
                "memberUids" to pair,
                "memberNames" to mapOf(uid to me.username, otherUserId to otherUsername),
                "lastMessageText" to preview,
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to mapOf(uid to 0L, otherUserId to 1L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatars.isNotEmpty()) payload["memberAvatars"] = avatars
            convRef.set(payload).await()
        } else {
            val currentUnreads = (existingSnap.get("unreadCounts") as? Map<*, *>)?.entries
                ?.associate { (k, v) -> k.toString() to ((v as? Number)?.toLong() ?: 0L) }
                ?.toMutableMap() ?: mutableMapOf()
            currentUnreads[uid] = 0L
            currentUnreads[otherUserId] = (currentUnreads[otherUserId] ?: 0L) + 1L

            val updates = mutableMapOf<String, Any>(
                "lastMessageText" to preview,
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to currentUnreads,
                "memberNames" to mapOf(uid to me.username, otherUserId to otherUsername),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatars.isNotEmpty()) updates["memberAvatars"] = avatars
            convRef.update(updates).await()
        }

        val msgRef = convRef.collection("messages").document()
        val msgPayload = mutableMapOf<String, Any>(
            "conversationId" to conversationId,
            "memberUids" to pair,
            "senderId" to uid,
            "text" to text.trim().take(1000),
            "mediaType" to mediaType,
            "readBy" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (mediaData.isNotBlank()) msgPayload["mediaData"] = mediaData
        msgRef.set(msgPayload).await()

        socialRepository.sendNotification(
            recipientId = otherUserId,
            actor = me,
            type = "MESSAGE",
            targetId = conversationId,
            message = "@${me.username}: ${preview.take(60)}"
        )

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "conversations/$conversationId/messages")
        Result.failure(e)
    }

    suspend fun markMessagesRead(
        conversationId: String,
        messages: List<MessageItem>
    ): Result<Unit> = try {
        val uid = requireUserId()
        val convRef = db.collection("conversations").document(conversationId)
        val snap = convRef.get().await()
        if (snap.exists()) {
            val currentUnreads = (snap.get("unreadCounts") as? Map<*, *>)?.entries
                ?.associate { (k, v) -> k.toString() to ((v as? Number)?.toLong() ?: 0L) }
                ?.toMutableMap() ?: mutableMapOf()
            if ((currentUnreads[uid] ?: 0L) > 0L) {
                currentUnreads[uid] = 0L
                convRef.update(
                    mapOf("unreadCounts" to currentUnreads, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }
        messages.filter { uid !in it.readBy && it.senderId != uid && it.id.isNotBlank() }.forEach { msg ->
            convRef.collection("messages").document(msg.id)
                .update("readBy", (msg.readBy + uid).distinct().take(2))
                .await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
