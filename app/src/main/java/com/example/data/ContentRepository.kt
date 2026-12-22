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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ContentRepository(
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
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observePublicPosts(): Flow<List<PostItem>> =
        db.collection("posts")
            .whereEqualTo("removed", false)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "posts")
                }
                throw error
            }

    fun observeUserPosts(authorId: String): Flow<List<PostItem>> =
        db.collection("posts")
            .whereEqualTo("authorId", authorId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.removed }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "posts")
                }
                throw error
            }

    fun observeAllPostsForAdmin(): Flow<List<PostItem>> =
        db.collection("posts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "posts")
                }
                throw error
            }

    fun observeActiveStories(): Flow<List<StoryItem>> =
        db.collection("stories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val now = System.currentTimeMillis()
                snapshot.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtEpochMs > now || it.highlightTitle.isNotBlank() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "stories")
                }
                throw error
            }

    fun observePostLikes(postId: String): Flow<Set<String>> =
        db.collection("posts").document(postId).collection("likes")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "posts/$postId/likes")
                }
                throw error
            }

    fun observeComments(postId: String): Flow<List<CommentItem>> =
        db.collection("posts").document(postId).collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "posts/$postId/comments")
                }
                throw error
            }

    fun observeStoryViewers(storyId: String): Flow<List<StoryViewerItem>> =
        db.collection("stories").document(storyId).collection("viewers")
            .orderBy("viewedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StoryViewerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(root, OperationType.LIST, "stories/$storyId/viewers")
                }
                throw error
            }

    suspend fun createPostOrReel(
        author: UserProfile,
        mediaKind: String,
        mediaType: String,
        mediaItems: List<String>,
        videoUri: String,
        filterName: String,
        aspectRatio: String,
        caption: String,
        location: String,
        taggedUsers: List<String>,
        visibility: String
    ): Result<String> = try {
        val uid = requireUserId()
        require(mediaItems.isNotEmpty()) { "Select at least one photo or video." }
        val docRef = db.collection("posts").document()
        val hashtags = MediaUtils.extractHashtags(caption)
        val payload = mutableMapOf<String, Any>(
            "authorId" to uid,
            "authorUsername" to author.username.ifBlank { "luma_user" }.take(30),
            "authorDisplayName" to author.displayName.ifBlank { author.username }.take(50),
            "mediaKind" to mediaKind,
            "mediaType" to mediaType,
            "mediaItems" to mediaItems.take(4),
            "filterName" to filterName.take(30),
            "aspectRatio" to aspectRatio.take(16),
            "caption" to caption.trim().take(500),
            "hashtags" to hashtags,
            "taggedUsers" to taggedUsers.map { it.trim().removePrefix("@") }.filter { it.isNotBlank() }.take(10),
            "location" to location.trim().take(80),
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "sharesCount" to 0L,
            "visibility" to visibility,
            "removed" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (author.avatarData.isNotBlank()) payload["authorAvatarData"] = author.avatarData
        if (videoUri.isNotBlank()) payload["videoUri"] = videoUri.take(500)
        docRef.set(payload).await()

        db.collection("users").document(uid).update(
            mapOf(
                "postsCount" to (author.postsCount + 1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts")
        Result.failure(e)
    }

    suspend fun editPost(
        postId: String,
        caption: String,
        location: String,
        visibility: String
    ): Result<Unit> = try {
        requireUserId()
        val hashtags = MediaUtils.extractHashtags(caption)
        db.collection("posts").document(postId).update(
            mapOf(
                "caption" to caption.trim().take(500),
                "hashtags" to hashtags,
                "location" to location.trim().take(80),
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun deletePost(postId: String, author: UserProfile): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("posts").document(postId).delete().await()
        val nextCount = (author.postsCount - 1L).coerceAtLeast(0L)
        db.collection("users").document(uid).update(
            mapOf("postsCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun toggleLike(post: PostItem, actor: UserProfile): Result<Boolean> = try {
        val uid = requireUserId()
        val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
        val postRef = db.collection("posts").document(post.id)
        val currentlyLiked = likeRef.get().await().exists()
        val currentLikes = postRef.get().await().getLong("likesCount") ?: post.likesCount

        if (currentlyLiked) {
            likeRef.delete().await()
            if (currentLikes > 0L) {
                postRef.update(
                    mapOf("likesCount" to (currentLikes - 1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(false)
        } else {
            likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            postRef.update(
                mapOf("likesCount" to (currentLikes + 1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            socialRepository.sendNotification(
                recipientId = post.authorId,
                actor = actor,
                type = "LIKE",
                targetId = post.id,
                message = "@${actor.username} liked your ${if (post.mediaKind == "REEL") "reel" else "post"}"
            )
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes")
        Result.failure(e)
    }

    suspend fun incrementShare(postId: String): Result<Unit> = try {
        requireUserId()
        val postRef = db.collection("posts").document(postId)
        val current = postRef.get().await().getLong("sharesCount") ?: 0L
        postRef.update(mapOf("sharesCount" to (current + 1L), "updatedAt" to FieldValue.serverTimestamp())).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addComment(post: PostItem, actor: UserProfile, text: String): Result<Unit> = try {
        val uid = requireUserId()
        val trimmed = text.trim().take(300)
        require(trimmed.isNotBlank()) { "Comment cannot be empty." }
        val postRef = db.collection("posts").document(post.id)
        val commentRef = postRef.collection("comments").document()
        val payload = mutableMapOf<String, Any>(
            "postId" to post.id,
            "authorId" to uid,
            "authorUsername" to actor.username.ifBlank { "luma_user" }.take(30),
            "text" to trimmed,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (actor.avatarData.isNotBlank()) payload["authorAvatarData"] = actor.avatarData
        commentRef.set(payload).await()
        val currentCount = postRef.get().await().getLong("commentsCount") ?: post.commentsCount
        postRef.update(mapOf("commentsCount" to (currentCount + 1L), "updatedAt" to FieldValue.serverTimestamp())).await()
        socialRepository.sendNotification(
            recipientId = post.authorId,
            actor = actor,
            type = "COMMENT",
            targetId = post.id,
            message = "@${actor.username} commented: ${trimmed.take(60)}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments")
        Result.failure(e)
    }

    suspend fun createStory(
        author: UserProfile,
        mediaType: String,
        mediaData: String,
        videoUri: String,
        caption: String,
        highlightTitle: String
    ): Result<String> = try {
        val uid = requireUserId()
        val docRef = db.collection("stories").document()
        val payload = mutableMapOf<String, Any>(
            "authorId" to uid,
            "authorUsername" to author.username.ifBlank { "luma_user" }.take(30),
            "mediaType" to mediaType,
            "mediaData" to mediaData,
            "active" to true,
            "expiresAtEpochMs" to (System.currentTimeMillis() + 24L * 60L * 60L * 1000L),
            "viewsCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (author.avatarData.isNotBlank()) payload["authorAvatarData"] = author.avatarData
        if (videoUri.isNotBlank()) payload["videoUri"] = videoUri.take(500)
        if (caption.isNotBlank()) payload["caption"] = caption.trim().take(160)
        if (highlightTitle.isNotBlank()) payload["highlightTitle"] = highlightTitle.trim().take(30)
        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "stories")
        Result.failure(e)
    }

    suspend fun recordStoryView(story: StoryItem, viewer: UserProfile): Result<Unit> = try {
        val uid = requireUserId()
        val storyRef = db.collection("stories").document(story.id)
        val viewerRef = storyRef.collection("viewers").document(uid)
        val alreadyViewed = viewerRef.get().await().exists()
        if (!alreadyViewed) {
            val payload = mutableMapOf<String, Any>(
                "viewerId" to uid,
                "viewerUsername" to viewer.username.ifBlank { "luma_user" }.take(30),
                "viewedAt" to FieldValue.serverTimestamp()
            )
            if (viewer.avatarData.isNotBlank()) payload["viewerAvatarData"] = viewer.avatarData
            viewerRef.set(payload).await()
            val currentViews = storyRef.get().await().getLong("viewsCount") ?: story.viewsCount
            storyRef.update("viewsCount", currentViews + 1L).await()
        } else {
            viewerRef.update("viewedAt", FieldValue.serverTimestamp()).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateStoryHighlight(storyId: String, title: String): Result<Unit> = try {
        requireUserId()
        db.collection("stories").document(storyId).update("highlightTitle", title.trim().take(30)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "stories/$storyId")
        Result.failure(e)
    }

    suspend fun adminSetPostRemoved(postId: String, removed: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("posts").document(postId)
            .update(mapOf("removed" to removed, "updatedAt" to FieldValue.serverTimestamp())).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }
}
