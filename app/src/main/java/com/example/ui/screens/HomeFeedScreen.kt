package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.data.PostItem
import com.example.data.StoryItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaMediaImage
import com.example.ui.components.LumaWordmark
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.LikeRed
import com.example.ui.theme.PrismGradientBrush
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismPurple
import com.example.viewmodel.LumaViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: LumaViewModel,
    onOpenNotifications: () -> Unit,
    onOpenChatList: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenStoryViewer: (String) -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenHashtagSearch: (String) -> Unit,
    onOpenCreatePost: () -> Unit
) {
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val stories by viewModel.activeStories.collectAsStateWithLifecycle()
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
    val me = (myProfileState as? UiState.Success)?.data
    val unreadNotifs = notifications.count { !it.read }
    val unreadDms = conversations.sumOf { (it.unreadCounts[viewModel.currentUserId] ?: 0L).toInt() }

    var activeCommentPost by remember { mutableStateOf<PostItem?>(null) }
    var editingPost by remember { mutableStateOf<PostItem?>(null) }
    var reportingPost by remember { mutableStateOf<PostItem?>(null) }

    val groupedStories = remember(stories, blockedIds) {
        stories.filter { it.authorId !in blockedIds }
            .groupBy { it.authorId }
    }
    val suggestedUsers = remember(users, followingIds, blockedIds) {
        users.filter { it.userId != viewModel.currentUserId && it.userId !in followingIds && it.userId !in blockedIds }
            .take(10)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LumaWordmark(fontSize = 26)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (unreadNotifs > 0) {
                        BadgeDot(
                            count = unreadNotifs,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = onOpenChatList,
                        modifier = Modifier.testTag("home_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MailOutline,
                            contentDescription = "Messages",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (unreadDms > 0) {
                        BadgeDot(
                            count = unreadDms,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                        )
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.triggerRefresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            when (val state = postsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = "Feed temporarily unavailable",
                            subtitle = state.message
                        )
                    }
                }
                is UiState.Success -> {
                    val visiblePosts = remember(state.data, blockedIds) {
                        state.data.filter { it.authorId !in blockedIds }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        // Stories tray
                        item(key = "stories_tray") {
                            StoriesTray(
                                me = me,
                                groupedStories = groupedStories,
                                onAddStory = onOpenCreateStory,
                                onOpenStory = onOpenStoryViewer
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (visiblePosts.isEmpty()) {
                            item(key = "empty_feed") {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.PhotoLibrary,
                                        title = "Welcome to Luma",
                                        subtitle = "Your live cloud feed is ready. Share your first photo or publish the starter showcase to explore posts, reels, and stories right away.",
                                        actionLabel = "Publish Showcase",
                                        onAction = { viewModel.publishStarterShowcasePosts() }
                                    )
                                    TextButton(
                                        onClick = onOpenCreatePost,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text("Or upload from gallery / camera")
                                    }
                                }
                            }
                        } else {
                            items(visiblePosts, key = { it.id }) { post ->
                                FeedPostCard(
                                    post = post,
                                    currentUserId = viewModel.currentUserId,
                                    isFollowing = post.authorId in followingIds,
                                    isSaved = post.id in savedIds,
                                    viewModel = viewModel,
                                    onAuthorClick = { onOpenUserProfile(post.authorId) },
                                    onCommentClick = { activeCommentPost = post },
                                    onFollowToggle = {
                                        val target = users.firstOrNull { it.userId == post.authorId }
                                            ?: UserProfile(
                                                userId = post.authorId,
                                                username = post.authorUsername,
                                                displayName = post.authorDisplayName,
                                                avatarData = post.authorAvatarData
                                            )
                                        viewModel.toggleFollow(target)
                                    },
                                    onEditClick = { editingPost = post },
                                    onDeleteClick = { viewModel.deletePost(post.id) },
                                    onReportClick = { reportingPost = post },
                                    onHashtagClick = onOpenHashtagSearch
                                )
                            }
                        }

                        // Suggested accounts carousel
                        if (suggestedUsers.isNotEmpty()) {
                            item(key = "suggested_accounts") {
                                SuggestedAccountsSection(
                                    users = suggestedUsers,
                                    onProfileClick = onOpenUserProfile,
                                    onFollowClick = { viewModel.toggleFollow(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeCommentPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { activeCommentPost = null }
        )
    }

    editingPost?.let { post ->
        EditPostDialog(
            post = post,
            onDismiss = { editingPost = null },
            onSave = { caption, location, visibility ->
                viewModel.editPost(post.id, caption, location, visibility) {
                    editingPost = null
                }
            }
        )
    }

    reportingPost?.let { post ->
        ReportContentDialog(
            title = "Report ${if (post.mediaKind == "REEL") "Reel" else "Post"}",
            onDismiss = { reportingPost = null },
            onSubmit = { reason ->
                viewModel.reportContent(
                    targetType = post.mediaKind,
                    targetId = post.id,
                    targetSummary = "@${post.authorUsername}: ${post.caption.take(80)}",
                    reason = reason
                )
                reportingPost = null
            }
        )
    }
}

@Composable
private fun BadgeDot(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(PrismPink),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (count > 9) "9+" else count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
private fun StoriesTray(
    me: UserProfile?,
    groupedStories: Map<String, List<StoryItem>>,
    onAddStory: () -> Unit,
    onOpenStory: (String) -> Unit
) {
    val myStories = me?.let { groupedStories[it.userId] }.orEmpty()
    val others = groupedStories.entries.filter { it.key != me?.userId }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "your_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable {
                        if (myStories.isNotEmpty() && me != null) onOpenStory(me.userId)
                        else onAddStory()
                    }
                    .testTag("story_your_item")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    LumaAvatar(
                        avatarData = me?.avatarData.orEmpty(),
                        username = me?.username.orEmpty(),
                        size = 62.dp,
                        hasStoryRing = myStories.isNotEmpty()
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(PrismGradientBrush)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .clickable(onClick = onAddStory),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add story",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Your Story",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(others, key = { it.key }) { (authorId, authorStories) ->
            val first = authorStories.first()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable { onOpenStory(authorId) }
            ) {
                LumaAvatar(
                    avatarData = first.authorAvatarData,
                    username = first.authorUsername,
                    size = 62.dp,
                    hasStoryRing = true
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = first.authorUsername,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FeedPostCard(
    post: PostItem,
    currentUserId: String,
    isFollowing: Boolean,
    isSaved: Boolean,
    viewModel: LumaViewModel,
    onAuthorClick: () -> Unit,
    onCommentClick: () -> Unit,
    onFollowToggle: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit,
    onHashtagClick: (String) -> Unit
) {
    val context = LocalContext.current
    val likesFlow = remember(post.id) { viewModel.observeLikesFor(post.id) }
    val likedUids by likesFlow.collectAsStateWithLifecycle(initialValue = emptySet())
    val isLiked = currentUserId in likedUids
    val isMine = post.authorId == currentUserId

    var showHeartBurst by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LumaAvatar(
                avatarData = post.authorAvatarData,
                username = post.authorUsername,
                size = 38.dp,
                hasStoryRing = false,
                onClick = onAuthorClick
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAuthorClick)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = post.authorUsername,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VerifiedBadge(size = 14.dp)
                }
                if (post.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = post.location,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isMine && !isFollowing) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clickable(onClick = onFollowToggle)
                        .padding(end = 4.dp)
                ) {
                    Text(
                        text = "Follow",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Post options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    if (isMine) {
                        DropdownMenuItem(
                            text = { Text("Edit Post") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { showMenu = false; onEditClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; onDeleteClick() }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(if (isFollowing) "Unfollow" else "Follow") },
                            onClick = { showMenu = false; onFollowToggle() }
                        )
                        DropdownMenuItem(
                            text = { Text("Report Content", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; onReportClick() }
                        )
                    }
                }
            }
        }

        // Media Carousel / Reel thumbnail with double-tap like
        val mediaList = post.mediaItems.ifEmpty { listOf("asset:img_feed_neon_city") }
        val pagerState = rememberPagerState(pageCount = { mediaList.size })

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(22.dp))
                .aspectRatio(if (post.mediaKind == "REEL") 0.85f else 1.05f)
                .pointerInput(post.id, isLiked) {
                    detectTapGestures(
                        onDoubleTap = {
                            showHeartBurst = true
                            if (!isLiked) viewModel.toggleLike(post)
                        }
                    )
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                LumaMediaImage(
                    mediaData = mediaList[page],
                    contentDescription = post.caption,
                    filterName = post.filterName,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (post.mediaKind == "REEL") {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x9908080F),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("REEL", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            if (mediaList.size > 1) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xAA08080F),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${mediaList.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            this@Column.AnimatedVisibility(
                visible = showHeartBurst,
                enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(92.dp)
                )
            }
        }

        // Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.toggleLike(post) },
                modifier = Modifier.testTag("like_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) LikeRed else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(25.dp)
                )
            }
            Text(
                text = MediaUtils.formatCompactCount(post.likesCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onCommentClick,
                modifier = Modifier.testTag("comment_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comment",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = MediaUtils.formatCompactCount(post.commentsCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.width(4.dp))
            IconButton(onClick = {
                viewModel.incrementShare(post.id)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Check out @${post.authorUsername} on Luma: ${post.caption}")
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share via"))
            }) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = { viewModel.toggleSave(post.id) },
                modifier = Modifier.testTag("save_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Caption, hashtags & timestamp
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (post.caption.isNotBlank()) {
                val annotated = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                        append("${post.authorUsername} ")
                    }
                    post.caption.split(" ").forEach { token ->
                        if (token.startsWith("#") || token.startsWith("@")) {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)) {
                                append("$token ")
                            }
                        } else {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                append("$token ")
                            }
                        }
                    }
                }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable {
                        val firstTag = post.hashtags.firstOrNull()
                        if (firstTag != null) onHashtagClick(firstTag)
                    }
                )
            }
            if (post.taggedUsers.isNotEmpty()) {
                Text(
                    text = "Tagged: ${post.taggedUsers.joinToString(", ") { "@$it" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "${MediaUtils.formatRelativeTime(post.createdAt)} · View all ${post.commentsCount} comments",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable(onClick = onCommentClick)
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SuggestedAccountsSection(
    users: List<UserProfile>,
    onProfileClick: (String) -> Unit,
    onFollowClick: (UserProfile) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = "Suggested Creators",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(users, key = { it.userId }) { user ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .width(146.dp)
                        .clickable { onProfileClick(user.userId) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LumaAvatar(
                            avatarData = user.avatarData,
                            username = user.username,
                            size = 54.dp,
                            hasStoryRing = true
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onFollowClick(user) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrismPurple),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Follow", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditPostDialog(
    post: PostItem,
    onDismiss: () -> Unit,
    onSave: (caption: String, location: String, visibility: String) -> Unit
) {
    var caption by remember { mutableStateOf(post.caption) }
    var location by remember { mutableStateOf(post.location) }
    var visibility by remember { mutableStateOf(post.visibility) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Post") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(500) },
                    label = { Text("Caption & #hashtags") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(80) },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PUBLIC", "PRIVATE").forEach { option ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (visibility == option) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { visibility = option }
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(caption, location, visibility) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReportContentDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val reasons = listOf("Spam or scam", "Harassment", "Inappropriate content", "Impersonation", "Other")
    var selected by remember { mutableStateOf(reasons.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select a reason for review by Luma moderators:", style = MaterialTheme.typography.bodySmall)
                reasons.forEach { reason ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected == reason) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = reason }
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(selected) }) {
                Text("Submit Report", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
