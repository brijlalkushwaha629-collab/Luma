package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaMediaImage
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismPurple
import com.example.ui.theme.VerifiedBlue
import com.example.viewmodel.LumaViewModel

@Composable
fun AdminPanelScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val users by viewModel.adminUsers.collectAsStateWithLifecycle()
    val posts by viewModel.adminPosts.collectAsStateWithLifecycle()
    val reports by viewModel.adminReports.collectAsStateWithLifecycle()
    var tabIndex by remember { mutableIntStateOf(0) }

    val totalLikes = remember(posts) { posts.sumOf { it.likesCount } }
    val pendingReports = remember(reports) { reports.count { it.status == "PENDING" } }
    val totalReels = remember(posts) { posts.count { it.mediaKind == "REEL" } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Admin Console", style = MaterialTheme.typography.titleLarge)
        }

        // Analytics summary cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsCard("Users", users.size.toString(), PrismPurple, Modifier.weight(1f))
            AnalyticsCard("Posts", posts.size.toString(), VerifiedBlue, Modifier.weight(1f))
            AnalyticsCard("Reels", totalReels.toString(), PrismPink, Modifier.weight(1f))
            AnalyticsCard("Reports", pendingReports.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
        }
        Text(
            text = "Total engagement likes across platform: ${MediaUtils.formatCompactCount(totalLikes)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        Spacer(Modifier.height(6.dp))
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Users") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Content") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Reports") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    if (users.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.Groups, "No users found", "Registered accounts appear here.") }
                    } else {
                        items(users, key = { it.userId }) { user ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LumaAvatar(user.avatarData, user.username, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${user.username}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (user.suspended) "Suspended" else if (user.verified) "Verified Creator" else "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.suspended) MaterialTheme.colorScheme.error else OnlineGreen
                                        )
                                    }
                                    IconButton(onClick = { viewModel.adminToggleVerified(user.userId, !user.verified) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Toggle verification",
                                            tint = if (user.verified) VerifiedBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.adminToggleSuspend(user.userId, !user.suspended) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = "Suspend account",
                                            tint = if (user.suspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (posts.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.PhotoLibrary, "No posts or reels", "Published content appears here.") }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LumaMediaImage(
                                        mediaData = post.mediaItems.firstOrNull().orEmpty(),
                                        contentDescription = post.caption,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${post.authorUsername} · ${post.mediaKind}", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = post.caption.ifBlank { "(No caption)" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (post.removed) {
                                            Text("Removed by admin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.adminTogglePostRemoved(post.id, !post.removed) }) {
                                        Icon(
                                            imageVector = if (post.removed) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Delete,
                                            contentDescription = if (post.removed) "Restore" else "Remove",
                                            tint = if (post.removed) OnlineGreen else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (reports.isEmpty()) {
                        item { EmptyStateCard(Icons.Rounded.Flag, "No reports", "User-submitted moderation reports appear here.") }
                    } else {
                        items(reports, key = { it.id }) { report ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = if (report.status == "PENDING") BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(0.5f)) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${report.targetType} · ${report.reason}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = report.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (report.status == "PENDING") MaterialTheme.colorScheme.error else OnlineGreen
                                        )
                                    }
                                    Text(report.targetSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("Reported by @${report.reporterUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (report.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { viewModel.adminResolveReport(report.id, "RESOLVED") }) {
                                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Resolve")
                                            }
                                            TextButton(onClick = { viewModel.adminResolveReport(report.id, "DISMISSED") }) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
