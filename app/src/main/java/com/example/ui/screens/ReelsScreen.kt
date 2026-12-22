package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.components.VideoPlayerView
import com.example.ui.theme.LikeRed
import com.example.viewmodel.LumaViewModel

@Composable
fun ReelsScreen(
    viewModel: LumaViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenUploadReel: () -> Unit
) {
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }

    val reels = remember(postsState, blockedIds) {
        val all = (postsState as? UiState.Success)?.data.orEmpty()
        all.filter { it.mediaKind == "REEL" && it.authorId !in blockedIds }
            .ifEmpty { all.filter { it.authorId !in blockedIds } }
    }

    var activeCommentPost by remember { mutableStateOf<PostItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (reels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "No reels yet",
                    subtitle = "Upload a vertical 9:16 video or showcase reel to kick off the Reels stream.",
                    actionLabel = "Upload Reel",
                    onAction = onOpenUploadReel
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("reels_vertical_pager")
            ) { page ->
                val reel = reels[page]
                val isCurrentPage = pagerState.currentPage == page
                ReelPageItem(
                    reel = reel,
                    isActive = isCurrentPage,
                    currentUserId = viewModel.currentUserId,
                    isFollowing = reel.authorId in followingIds,
                    isSaved = reel.id in savedIds,
                    viewModel = viewModel,
                    onAuthorClick = { onOpenUserProfile(reel.authorId) },
                    onCommentClick = { activeCommentPost = reel },
                    onFollowToggle = {
                        val target = users.firstOrNull { it.userId == reel.authorId }
                            ?: UserProfile(
                                userId = reel.authorId,
                                username = reel.authorUsername,
                                displayName = reel.authorDisplayName,
                                avatarData = reel.authorAvatarData
                            )
                        viewModel.toggleFollow(target)
                    }
                )
            }
        }

        // Top Reels overlay bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Reels",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onOpenUploadReel,
                modifier = Modifier.testTag("reels_upload_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = "Upload reel",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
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
}

@Composable
private fun ReelPageItem(
    reel: PostItem,
    isActive: Boolean,
    currentUserId: String,
    isFollowing: Boolean,
    isSaved: Boolean,
    viewModel: LumaViewModel,
    onAuthorClick: () -> Unit,
    onCommentClick: () -> Unit,
    onFollowToggle: () -> Unit
) {
    val context = LocalContext.current
    val likesFlow = remember(reel.id) { viewModel.observeLikesFor(reel.id) }
    val likedUids by likesFlow.collectAsStateWithLifecycle(initialValue = emptySet())
    val isLiked = currentUserId in likedUids
    val isMine = reel.authorId == currentUserId

    var isPaused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id, isLiked) {
                detectTapGestures(
                    onTap = { isPaused = !isPaused },
                    onDoubleTap = { if (!isLiked) viewModel.toggleLike(reel) }
                )
            }
    ) {
        if (reel.mediaType == "VIDEO" && reel.videoUri.isNotBlank()) {
            VideoPlayerView(
                videoUriString = reel.videoUri,
                isPlaying = isActive && !isPaused,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LumaMediaImage(
                mediaData = reel.mediaItems.firstOrNull().orEmpty(),
                contentDescription = reel.caption,
                filterName = reel.filterName,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom gradient scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC06060D)))
                )
        )

        AnimatedVisibility(
            visible = isPaused && reel.mediaType == "VIDEO",
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(44.dp))
            }
        }

        // Right vertical action rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = { viewModel.toggleLike(reel) }) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like reel",
                        tint = if (isLiked) LikeRed else Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = MediaUtils.formatCompactCount(reel.likesCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onCommentClick) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment reel",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = MediaUtils.formatCompactCount(reel.commentsCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            IconButton(onClick = { viewModel.toggleSave(reel.id) }) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save reel",
                    tint = if (isSaved) Color(0xFFA78BFA) else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = {
                    viewModel.incrementShare(reel.id)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Watch @${reel.authorUsername}'s reel on Luma: ${reel.caption}")
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Reel"))
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share reel",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = MediaUtils.formatCompactCount(reel.sharesCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Bottom-left creator info & caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LumaAvatar(
                    avatarData = reel.authorAvatarData,
                    username = reel.authorUsername,
                    size = 38.dp,
                    onClick = onAuthorClick
                )
                Text(
                    text = "@${reel.authorUsername}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                )
                VerifiedBadge(size = 15.dp)
                if (!isMine) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) Color(0x44FFFFFF) else Color(0xCCEC4899),
                        modifier = Modifier.clickable(onClick = onFollowToggle)
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (reel.caption.isNotBlank()) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                    text = "Original Audio · ${reel.authorUsername}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}
