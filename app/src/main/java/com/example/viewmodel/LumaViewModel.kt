package com.example.viewmodel

import android.net.Uri
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockedUserItem
import com.example.data.CommentItem
import com.example.data.ContentRepository
import com.example.data.ConversationItem
import com.example.data.MediaUtils
import com.example.data.MessageItem
import com.example.data.MessagingRepository
import com.example.data.NotificationEntry
import com.example.data.PostItem
import com.example.data.PreferencesStore
import com.example.data.ReportItem
import com.example.data.SocialRepository
import com.example.data.StoryItem
import com.example.data.StoryViewerItem
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.extractFirestoreErrorMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LumaViewModel(
    val currentUserId: String,
    val socialRepository: SocialRepository,
    val contentRepository: ContentRepository,
    val messagingRepository: MessagingRepository,
    private val preferencesStore: PreferencesStore
) : ViewModel() {

    val isAdmin: Boolean = socialRepository.isAdminUser()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _darkModeOverride = MutableStateFlow<Boolean?>(null)
    val darkMode: StateFlow<Boolean> = combine(
        preferencesStore.darkModeFlow,
        _darkModeOverride
    ) { stored, override -> override ?: stored }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        socialRepository.observeUserProfile(currentUserId)
            .toUiStateFlow()

    val myPrivateInfo: StateFlow<UserPrivateInfo?> =
        socialRepository.observePrivateInfo(currentUserId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeUsers: StateFlow<List<UserProfile>> =
        socialRepository.observeActiveUsers()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIds: StateFlow<Set<String>> =
        socialRepository.observeFollowingIds(currentUserId)
            .catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val savedPostIds: StateFlow<Set<String>> =
        socialRepository.observeSavedPostIds(currentUserId)
            .catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockedUsers: StateFlow<List<BlockedUserItem>> =
        socialRepository.observeBlockedUsers(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationEntry>> =
        socialRepository.observeNotifications(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicPostsState: StateFlow<UiState<List<PostItem>>> =
        contentRepository.observePublicPosts()
            .toUiStateFlow()

    val activeStories: StateFlow<List<StoryItem>> =
        contentRepository.observeActiveStories()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<ConversationItem>> =
        messagingRepository.observeConversations(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin streams (only collected when Admin screen is opened)
    val adminUsers: StateFlow<List<UserProfile>> by lazy {
        if (isAdmin) {
            socialRepository.observeAllUsersForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else MutableStateFlow(emptyList())
    }

    val adminPosts: StateFlow<List<PostItem>> by lazy {
        if (isAdmin) {
            contentRepository.observeAllPostsForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else MutableStateFlow(emptyList())
    }

    val adminReports: StateFlow<List<ReportItem>> by lazy {
        if (isAdmin) {
            socialRepository.observeReportsForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else MutableStateFlow(emptyList())
    }

    init {
        viewModelScope.launch {
            socialRepository.setOnlineStatus(true)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val (root, isPureCancel) = extractFirestoreErrorMessage(error)
                if (isPureCancel) throw error
                emit(UiState.Error(root.message ?: "Unable to sync with Luma cloud."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun triggerRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(550L)
            _isRefreshing.value = false
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        _darkModeOverride.value = enabled
        viewModelScope.launch {
            preferencesStore.setDarkMode(enabled)
            val info = myPrivateInfo.value
            if (info != null) {
                socialRepository.updatePrivacyAndNotifications(
                    darkMode = enabled,
                    notifyLikes = info.notifyLikes,
                    notifyComments = info.notifyComments,
                    notifyFollows = info.notifyFollows,
                    notifyMessages = info.notifyMessages,
                    phone = info.phone
                )
            }
        }
    }

    fun currentProfileOrNull(): UserProfile? =
        (myProfileState.value as? UiState.Success)?.data

    fun completeOnboarding(
        username: String,
        displayName: String,
        bio: String,
        website: String,
        phone: String,
        avatarData: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = socialRepository.createOrCompleteProfile(
                username = username,
                displayName = displayName,
                bio = bio,
                website = website,
                phone = phone,
                avatarData = avatarData
            )
            result.onSuccess {
                _toastMessage.value = "Welcome to Luma, @$username!"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Could not save profile."
                onDone(false)
            }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        website: String,
        privateAccount: Boolean,
        avatarData: String?,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = socialRepository.updateProfile(displayName, username, bio, website, privateAccount, avatarData)
            result.onSuccess {
                _toastMessage.value = "Profile updated"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to update profile"
                onDone(false)
            }
        }
    }

    fun updateNotificationPrefs(
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean
    ) {
        val currentDark = darkMode.value
        val phone = myPrivateInfo.value?.phone.orEmpty()
        viewModelScope.launch {
            socialRepository.updatePrivacyAndNotifications(
                darkMode = currentDark,
                notifyLikes = notifyLikes,
                notifyComments = notifyComments,
                notifyFollows = notifyFollows,
                notifyMessages = notifyMessages,
                phone = phone
            )
        }
    }

    fun createPostOrReel(
        mediaKind: String,
        mediaType: String,
        mediaItems: List<String>,
        videoUri: String,
        filterName: String,
        aspectRatio: String,
        caption: String,
        location: String,
        taggedUsers: List<String>,
        visibility: String,
        onDone: (Boolean) -> Unit
    ) {
        val profile = currentProfileOrNull() ?: run {
            _toastMessage.value = "Finish setting up your profile first."
            onDone(false)
            return
        }
        viewModelScope.launch {
            val res = contentRepository.createPostOrReel(
                author = profile,
                mediaKind = mediaKind,
                mediaType = mediaType,
                mediaItems = mediaItems,
                videoUri = videoUri,
                filterName = filterName,
                aspectRatio = aspectRatio,
                caption = caption,
                location = location,
                taggedUsers = taggedUsers,
                visibility = visibility
            )
            res.onSuccess {
                _toastMessage.value = if (mediaKind == "REEL") "Reel published!" else "Post shared!"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Upload failed."
                onDone(false)
            }
        }
    }

    fun editPost(postId: String, caption: String, location: String, visibility: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            contentRepository.editPost(postId, caption, location, visibility)
                .onSuccess { _toastMessage.value = "Post updated"; onDone(true) }
                .onFailure { _toastMessage.value = it.message ?: "Could not edit post"; onDone(false) }
        }
    }

    fun deletePost(postId: String, onDone: () -> Unit = {}) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            contentRepository.deletePost(postId, profile)
                .onSuccess { _toastMessage.value = "Deleted"; onDone() }
                .onFailure { _toastMessage.value = it.message ?: "Delete failed" }
        }
    }

    fun toggleLike(post: PostItem) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            contentRepository.toggleLike(post, profile)
                .onFailure { _toastMessage.value = it.message ?: "Action failed" }
        }
    }

    fun incrementShare(postId: String) {
        viewModelScope.launch {
            contentRepository.incrementShare(postId)
        }
    }

    fun toggleSave(postId: String) {
        val saved = postId in savedPostIds.value
        viewModelScope.launch {
            socialRepository.toggleSavePost(postId, saved)
                .onSuccess { _toastMessage.value = if (saved) "Removed from saved" else "Saved" }
        }
    }

    fun addComment(post: PostItem, text: String, onDone: (Boolean) -> Unit) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            contentRepository.addComment(post, profile, text)
                .onSuccess { onDone(true) }
                .onFailure { _toastMessage.value = it.message ?: "Comment failed"; onDone(false) }
        }
    }

    fun toggleFollow(targetUser: UserProfile) {
        val me = currentProfileOrNull() ?: return
        if (targetUser.userId == me.userId) return
        val currentlyFollowing = targetUser.userId in followingIds.value
        viewModelScope.launch {
            socialRepository.toggleFollow(me, targetUser, currentlyFollowing)
                .onSuccess {
                    _toastMessage.value = if (currentlyFollowing) "Unfollowed @${targetUser.username}" else "Following @${targetUser.username}"
                }
                .onFailure { _toastMessage.value = it.message ?: "Follow action failed" }
        }
    }

    fun createStory(
        mediaType: String,
        mediaData: String,
        videoUri: String,
        caption: String,
        highlightTitle: String,
        onDone: (Boolean) -> Unit
    ) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            contentRepository.createStory(profile, mediaType, mediaData, videoUri, caption, highlightTitle)
                .onSuccess { _toastMessage.value = "Story posted for 24h!"; onDone(true) }
                .onFailure { _toastMessage.value = it.message ?: "Could not post story"; onDone(false) }
        }
    }

    fun recordStoryView(story: StoryItem) {
        val profile = currentProfileOrNull() ?: return
        if (story.authorId == profile.userId) return
        viewModelScope.launch {
            contentRepository.recordStoryView(story, profile)
        }
    }

    fun pinStoryHighlight(storyId: String, title: String) {
        viewModelScope.launch {
            contentRepository.updateStoryHighlight(storyId, title)
                .onSuccess { _toastMessage.value = "Added to Highlights" }
        }
    }

    fun replyToStory(story: StoryItem, text: String, onDone: (Boolean) -> Unit) {
        val me = currentProfileOrNull() ?: return
        if (story.authorId == me.userId || text.isBlank()) {
            onDone(false)
            return
        }
        val convId = MediaUtils.deterministicConversationId(me.userId, story.authorId)
        viewModelScope.launch {
            messagingRepository.sendMessage(
                conversationId = convId,
                me = me,
                otherUserId = story.authorId,
                otherUsername = story.authorUsername,
                otherAvatarData = story.authorAvatarData,
                text = text,
                mediaType = "STORY_REPLY",
                mediaData = story.mediaData
            ).onSuccess {
                _toastMessage.value = "Reply sent to @${story.authorUsername}"
                onDone(true)
            }.onFailure {
                _toastMessage.value = it.message ?: "Reply failed"
                onDone(false)
            }
        }
    }

    fun openOrStartChat(other: UserProfile, onReady: (String) -> Unit) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            messagingRepository.getOrCreateConversation(me, other)
                .onSuccess { onReady(it) }
                .onFailure { _toastMessage.value = it.message ?: "Could not open chat" }
        }
    }

    fun sendMessage(
        conversationId: String,
        otherUserId: String,
        otherUsername: String,
        otherAvatarData: String,
        text: String,
        mediaType: String = "TEXT",
        mediaData: String = "",
        onDone: (Boolean) -> Unit = {}
    ) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            messagingRepository.sendMessage(
                conversationId = conversationId,
                me = me,
                otherUserId = otherUserId,
                otherUsername = otherUsername,
                otherAvatarData = otherAvatarData,
                text = text,
                mediaType = mediaType,
                mediaData = mediaData
            ).onSuccess { onDone(true) }
                .onFailure { _toastMessage.value = it.message ?: "Failed to send"; onDone(false) }
        }
    }

    fun markConversationRead(conversationId: String, messages: List<MessageItem>) {
        viewModelScope.launch {
            messagingRepository.markMessagesRead(conversationId, messages)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            socialRepository.markNotificationRead(notifId)
        }
    }

    fun blockUser(targetUid: String, targetUsername: String) {
        viewModelScope.launch {
            socialRepository.blockUser(targetUid, targetUsername)
                .onSuccess { _toastMessage.value = "Blocked @$targetUsername" }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            socialRepository.unblockUser(targetUid)
                .onSuccess { _toastMessage.value = "Account unblocked" }
        }
    }

    fun reportContent(targetType: String, targetId: String, targetSummary: String, reason: String) {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            socialRepository.submitReport(me, targetType, targetId, targetSummary, reason)
                .onSuccess { _toastMessage.value = "Report submitted for review" }
                .onFailure { _toastMessage.value = it.message ?: "Could not submit report" }
        }
    }

    // Seed showcase starter posts using our generated Luma bundled drawables
    fun publishStarterShowcasePosts() {
        val me = currentProfileOrNull() ?: return
        viewModelScope.launch {
            val samples = listOf(
                Triple(
                    "asset:img_feed_neon_city",
                    "Blue hour hits different from above Shibuya. Reflections off rain-soaked glass #tokyo #neon #nightphotography #luma",
                    "Tokyo, Japan"
                ),
                Triple(
                    "asset:img_feed_coastal_sunset",
                    "Golden hour painting the Amalfi cliffs in violet and amber #travel #amalfi #sunset #coastal",
                    "Amalfi Coast, Italy"
                ),
                Triple(
                    "asset:img_feed_studio_art",
                    "Afternoon light refracting through hand-cut prisms in the studio today #design #studio #ceramics #prism",
                    "Kyoto Studio"
                )
            )
            samples.forEachIndexed { idx, (asset, caption, loc) ->
                contentRepository.createPostOrReel(
                    author = me,
                    mediaKind = if (idx == 0) "REEL" else "POST",
                    mediaType = "IMAGE",
                    mediaItems = listOf(asset),
                    videoUri = "",
                    filterName = if (idx == 0) "Aurora" else if (idx == 1) "Sunset" else "Prism",
                    aspectRatio = if (idx == 0) "9:16" else "4:5",
                    caption = caption,
                    location = loc,
                    taggedUsers = emptyList(),
                    visibility = "PUBLIC"
                )
            }
            contentRepository.createStory(
                author = me,
                mediaType = "IMAGE",
                mediaData = "asset:img_feed_coastal_sunset",
                videoUri = "",
                caption = "Chasing the sunset glow",
                highlightTitle = "Travel"
            )
            _toastMessage.value = "Starter showcase published to your feed!"
        }
    }

    // Admin actions
    fun adminToggleSuspend(userId: String, suspended: Boolean) {
        viewModelScope.launch {
            socialRepository.adminToggleUserSuspension(userId, suspended)
                .onSuccess { _toastMessage.value = if (suspended) "Account suspended" else "Account restored" }
                .onFailure { _toastMessage.value = it.message ?: "Admin action failed" }
        }
    }

    fun adminToggleVerified(userId: String, verified: Boolean) {
        viewModelScope.launch {
            socialRepository.adminToggleUserVerified(userId, verified)
                .onSuccess { _toastMessage.value = if (verified) "User verified" else "Verification removed" }
        }
    }

    fun adminTogglePostRemoved(postId: String, removed: Boolean) {
        viewModelScope.launch {
            contentRepository.adminSetPostRemoved(postId, removed)
                .onSuccess { _toastMessage.value = if (removed) "Content removed" else "Content restored" }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            socialRepository.adminUpdateReportStatus(reportId, status)
                .onSuccess { _toastMessage.value = "Report marked $status" }
        }
    }

    fun deleteAccount(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            socialRepository.deleteAccountData()
                .onSuccess { onDone(true) }
                .onFailure { _toastMessage.value = it.message ?: "Could not delete account data"; onDone(false) }
        }
    }

    fun compressAndUploadHint(context: Context, uri: Uri, cropRatio: String = "Original"): String? =
        MediaUtils.compressUriToDataUri(context, uri, cropRatio = cropRatio)

    fun observeCommentsFor(postId: String): Flow<List<CommentItem>> =
        contentRepository.observeComments(postId).catch { emit(emptyList()) }

    fun observeLikesFor(postId: String): Flow<Set<String>> =
        contentRepository.observePostLikes(postId).catch { emit(emptySet()) }

    fun observeMessagesFor(conversationId: String): Flow<List<MessageItem>> =
        messagingRepository.observeMessages(conversationId, currentUserId).catch { emit(emptyList()) }

    fun observeUserPostsFor(authorId: String): Flow<List<PostItem>> =
        contentRepository.observeUserPosts(authorId).catch { emit(emptyList()) }

    fun observeUserProfileFor(userId: String): Flow<UserProfile?> =
        socialRepository.observeUserProfile(userId).catch { emit(null) }

    fun observeStoryViewersFor(storyId: String): Flow<List<StoryViewerItem>> =
        contentRepository.observeStoryViewers(storyId).catch { emit(emptyList()) }
}
