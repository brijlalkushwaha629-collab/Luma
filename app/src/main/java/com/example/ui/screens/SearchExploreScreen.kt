package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.data.PostItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaMediaImage
import com.example.ui.components.VerifiedBadge
import com.example.viewmodel.LumaViewModel

@Composable
fun SearchExploreScreen(
    initialQuery: String = "",
    viewModel: LumaViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenReels: () -> Unit
) {
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val postsState by viewModel.publicPostsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()

    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var activePostDetail by remember { mutableStateOf<PostItem?>(null) }

    val allPosts = remember(postsState) {
        (postsState as? UiState.Success)?.data.orEmpty()
    }
    val trendingTags = remember(allPosts) {
        allPosts.flatMap { it.hashtags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .ifEmpty { listOf("luma", "tokyo", "sunset", "travel", "prism", "design") }
            .take(10)
    }

    val cleanQuery = query.trim().removePrefix("@").removePrefix("#").lowercase()
    val matchingUsers = remember(users, cleanQuery) {
        if (cleanQuery.isBlank()) users.take(8)
        else users.filter {
            it.username.lowercase().contains(cleanQuery) ||
                it.displayName.lowercase().contains(cleanQuery)
        }
    }
    val matchingPosts = remember(allPosts, cleanQuery) {
        if (cleanQuery.isBlank()) allPosts.sortedByDescending { it.likesCount * 2 + it.commentsCount }
        else allPosts.filter { post ->
            post.caption.lowercase().contains(cleanQuery) ||
                post.hashtags.any { it.lowercase().contains(cleanQuery) } ||
                post.location.lowercase().contains(cleanQuery) ||
                post.authorUsername.lowercase().contains(cleanQuery)
        }
    }
    val recommendedReels = remember(allPosts) {
        allPosts.filter { it.mediaKind == "REEL" }.sortedByDescending { it.likesCount }.take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(60) },
            placeholder = { Text("Search users, #hashtags, places...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Trending hashtags strip
            item(key = "trending_tags") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Trending Tags", style = MaterialTheme.typography.titleSmall)
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(trendingTags, key = { it }) { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (cleanQuery == tag.lowercase()) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable { query = "#$tag" }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Tag, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(tag, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Discover Creators
            if (matchingUsers.isNotEmpty()) {
                item(key = "creators_section") {
                    Text(
                        text = if (cleanQuery.isBlank()) "Discover Creators" else "Matching Users",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
                items(matchingUsers, key = { "user_${it.userId}" }) { user ->
                    val isFollowing = user.userId in followingIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(user.userId) }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LumaAvatar(
                            avatarData = user.avatarData,
                            username = user.username,
                            size = 44.dp,
                            hasStoryRing = false,
                            isOnline = user.online
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(user.username, style = MaterialTheme.typography.titleSmall)
                                if (user.verified) VerifiedBadge(size = 14.dp)
                            }
                            Text(
                                text = "${user.displayName} · ${MediaUtils.formatCompactCount(user.followersCount)} followers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (user.userId != viewModel.currentUserId) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { viewModel.toggleFollow(user) }
                            ) {
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recommended Reels horizontal row
            if (cleanQuery.isBlank() && recommendedReels.isNotEmpty()) {
                item(key = "recommended_reels") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recommended Reels",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(recommendedReels, key = { "rec_${it.id}" }) { reel ->
                                Box(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .aspectRatio(9f / 14f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenReels() }
                                ) {
                                    LumaMediaImage(
                                        mediaData = reel.mediaItems.firstOrNull().orEmpty(),
                                        contentDescription = reel.caption,
                                        filterName = reel.filterName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0x99000000),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = MediaUtils.formatCompactCount(reel.likesCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Explore Grid Header
            item(key = "explore_header") {
                Text(
                    text = if (cleanQuery.isBlank()) "Explore Trending" else "Posts & Reels (${matchingPosts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            if (matchingPosts.isEmpty()) {
                item(key = "empty_explore") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "No matching content",
                        subtitle = "Try another username, hashtag, or location.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                val rows = matchingPosts.chunked(3)
                items(rows.size, key = { "grid_row_$it" }) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowItems.forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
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
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    activePostDetail?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { activePostDetail = null }
        )
    }
}
