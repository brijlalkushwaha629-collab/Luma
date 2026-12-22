package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaMediaImage
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.PrismPurple
import com.example.viewmodel.LumaViewModel

@Composable
fun ProfileScreen(
    targetUserId: String,
    isRootTab: Boolean,
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenChat: (conversationId: String) -> Unit,
    onOpenStoryViewer: (ownerId: String) -> Unit
) {
    if (!isRootTab) BackHandler { onBack() }

    val context = LocalContext.current
    val isMe = targetUserId == viewModel.currentUserId

    val profileFlow = remember(targetUserId) { viewModel.observeUserProfileFor(targetUserId) }
    val profile by profileFlow.collectAsStateWithLifecycle(initialValue = null)
    val userPostsFlow = remember(targetUserId) { viewModel.observeUserPostsFor(targetUserId) }
    val userPosts by userPostsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val publicPostsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val stories by viewModel.activeStories.collectAsStateWithLifecycle()

    val isFollowing = targetUserId in followingIds
    val highlights = remember(stories, targetUserId) {
        stories.filter { it.authorId == targetUserId && it.highlightTitle.isNotBlank() }
            .distinctBy { it.highlightTitle }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var activePostDetail by remember { mutableStateOf<PostItem?>(null) }

    val photoPosts = remember(userPosts) { userPosts.filter { it.mediaKind == "POST" } }
    val reelPosts = remember(userPosts) { userPosts.filter { it.mediaKind == "REEL" } }
    val savedPosts = remember(publicPostsState, savedIds) {
        (publicPostsState as? UiState.Success)?.data.orEmpty().filter { it.id in savedIds }
    }

    val currentGridItems = when (selectedTab) {
        0 -> photoPosts
        1 -> reelPosts
        else -> savedPosts
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isRootTab) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (profile?.privateAccount == true) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Private", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = profile?.username?.ifBlank { "luma_user" } ?: "Profile",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile?.verified == true || (isMe && viewModel.isAdmin)) {
                    VerifiedBadge(size = 16.dp)
                }
            }
            if (isMe) {
                if (viewModel.isAdmin) {
                    IconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("profile_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Admin panel",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            } else if (profile != null) {
                IconButton(onClick = { showReportDialog = true }) {
                    Icon(Icons.Rounded.Flag, contentDescription = "Report user", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "profile_header") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LumaAvatar(
                            avatarData = profile?.avatarData.orEmpty(),
                            username = profile?.username.orEmpty(),
                            size = 82.dp,
                            hasStoryRing = stories.any { it.authorId == targetUserId },
                            isOnline = profile?.online == true,
                            onClick = {
                                if (stories.any { it.authorId == targetUserId }) onOpenStoryViewer(targetUserId)
                            }
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn(MediaUtils.formatCompactCount(userPosts.size.toLong()), "Posts")
                            StatColumn(MediaUtils.formatCompactCount(profile?.followersCount ?: 0L), "Followers")
                            StatColumn(MediaUtils.formatCompactCount(profile?.followingCount ?: 0L), "Following")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile?.displayName ?: "Luma Creator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = profile?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!profile?.website.isNullOrBlank()) {
                        val website = profile?.website.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clickable {
                                    val normalized = if (website.startsWith("http")) website else "https://$website"
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                    }
                                }
                        ) {
                            Icon(Icons.Rounded.Link, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = website,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Action buttons
                    if (isMe) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("edit_profile_button")
                            ) {
                                Text("Edit Profile")
                            }
                            if (userPosts.isEmpty()) {
                                Button(
                                    onClick = { viewModel.publishStarterShowcasePosts() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrismPurple),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Showcase", color = Color.White)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Follow @${profile?.username} on Luma!")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Profile"))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Share Profile")
                                }
                            }
                        }
                    } else if (profile != null) {
                        val target = profile!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleFollow(target) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else PrismPurple
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    color = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.openOrStartChat(target) { convId -> onOpenChat(convId) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Message")
                            }
                            IconButton(onClick = {
                                viewModel.blockUser(target.userId, target.username)
                            }) {
                                Icon(Icons.Rounded.Block, contentDescription = "Block user", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    // Story Highlights Strip
                    if (highlights.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(highlights, key = { it.id }) { highlight ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { onOpenStoryViewer(targetUserId) }
                                ) {
                                    LumaAvatar(
                                        avatarData = highlight.mediaData,
                                        username = highlight.highlightTitle,
                                        size = 54.dp,
                                        hasStoryRing = true,
                                        storySeen = true
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = highlight.highlightTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tabs: Posts | Reels | Saved (own profile)
            item(key = "profile_tabs") {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.GridOn, contentDescription = "Posts") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = "Reels") }
                    )
                    if (isMe) {
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = "Saved") }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (currentGridItems.isEmpty()) {
                item(key = "profile_empty") {
                    EmptyStateCard(
                        icon = when (selectedTab) {
                            1 -> Icons.Rounded.VideoLibrary
                            2 -> Icons.Rounded.Bookmark
                            else -> Icons.Rounded.GridOn
                        },
                        title = when (selectedTab) {
                            1 -> "No reels yet"
                            2 -> "No saved items"
                            else -> "No posts yet"
                        },
                        subtitle = if (isMe) "Create posts, reels, or bookmark favorites to build your gallery."
                        else "This creator hasn't shared anything in this tab yet.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val rows = currentGridItems.chunked(3)
                items(rows.size, key = { "prof_row_${selectedTab}_$it" }) { rowIdx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        rows[rowIdx].forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { activePostDetail = post }
                            ) {
                                LumaMediaImage(
                                    mediaData = post.mediaItems.firstOrNull().orEmpty(),
                                    contentDescription = post.caption,
                                    filterName = post.filterName,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (post.mediaKind == "REEL") {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Reel",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                        repeat(3 - rows[rowIdx].size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile!!,
            onDismiss = { showEditDialog = false },
            onSave = { display, user, bio, website, priv, avatar ->
                viewModel.updateProfile(display, user, bio, website, priv, avatar) {
                    showEditDialog = false
                }
            }
        )
    }

    if (showReportDialog && profile != null) {
        ReportContentDialog(
            title = "Report @${profile!!.username}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                viewModel.reportContent(
                    targetType = "USER",
                    targetId = profile!!.userId,
                    targetSummary = "@${profile!!.username} (${profile!!.displayName})",
                    reason = reason
                )
                showReportDialog = false
            }
        )
    }

    activePostDetail?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { activePostDetail = null }
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, website: String, privateAccount: Boolean, avatarData: String?) -> Unit
) {
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var website by remember { mutableStateOf(profile.website) }
    var privateAccount by remember { mutableStateOf(profile.privateAccount) }
    var newAvatar by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            newAvatar = MediaUtils.compressUriToDataUri(context, uri, maxDimension = 320, quality = 65, cropRatio = "1:1")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.clickable {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    LumaAvatar(
                        avatarData = newAvatar ?: profile.avatarData,
                        username = username,
                        size = 72.dp,
                        hasStoryRing = true
                    )
                }
                Text("Tap photo to change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(50) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30) },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(200) },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it.take(200) },
                    label = { Text("Website") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Private Account", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(displayName, username, bio, website, privateAccount, newAvatar) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
