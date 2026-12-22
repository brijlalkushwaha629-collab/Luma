package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.theme.LikeRed
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismPurple
import com.example.viewmodel.LumaViewModel

@Composable
fun NotificationsScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    BackHandler { onBack() }

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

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
            Text("Notifications", style = MaterialTheme.typography.titleLarge)
        }

        if (notifications.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Notifications,
                title = "All caught up",
                subtitle = "Likes, comments, follows, follow requests, and messages will appear here in real time.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    val icon = when (item.type) {
                        "LIKE" -> Icons.Rounded.Favorite
                        "COMMENT" -> Icons.Rounded.ChatBubble
                        "FOLLOW", "FOLLOW_REQUEST" -> Icons.Rounded.PersonAdd
                        "MESSAGE" -> Icons.Rounded.Mail
                        else -> Icons.Rounded.Notifications
                    }
                    val iconTint = when (item.type) {
                        "LIKE" -> LikeRed
                        "MESSAGE" -> PrismBlue
                        else -> PrismPurple
                    }
                    Surface(
                        color = if (!item.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.markNotificationRead(item.id)
                                when (item.type) {
                                    "MESSAGE" -> if (item.targetId.isNotBlank()) onOpenChat(item.targetId)
                                    "FOLLOW", "FOLLOW_REQUEST" -> onOpenProfile(item.actorId)
                                    else -> onOpenProfile(item.actorId)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LumaAvatar(item.actorAvatarData, item.actorUsername, size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.message, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = MediaUtils.formatRelativeTime(item.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(icon, contentDescription = item.type, tint = iconTint, modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onBack() }

    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val privateInfo by viewModel.myPrivateInfo.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()

    val profile = (myProfileState as? UiState.Success)?.data
    var showDeleteDialog by remember { mutableStateOf(false) }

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
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            SettingSwitchCard(
                icon = Icons.Rounded.DarkMode,
                title = "Dark Mode",
                subtitle = if (darkMode) "Cosmic Obsidian active" else "Gallery Daylight active",
                checked = darkMode,
                onCheckedChange = { viewModel.toggleDarkMode(it) },
                testTag = "settings_dark_mode_switch"
            )

            Spacer(Modifier.height(4.dp))
            Text("Privacy", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            if (profile != null) {
                SettingSwitchCard(
                    icon = Icons.Rounded.Lock,
                    title = "Private Account",
                    subtitle = "Approve new followers before they view your private posts",
                    checked = profile.privateAccount,
                    onCheckedChange = { enabled ->
                        viewModel.updateProfile(
                            displayName = profile.displayName,
                            username = profile.username,
                            bio = profile.bio,
                            website = profile.website,
                            privateAccount = enabled,
                            avatarData = null
                        ) {}
                    }
                )
            }

            Spacer(Modifier.height(4.dp))
            Text("Notifications", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            val info = privateInfo
            SettingSwitchCard(
                icon = Icons.Rounded.Favorite,
                title = "Likes",
                subtitle = "Notify when someone likes your post or reel",
                checked = info?.notifyLikes ?: true,
                onCheckedChange = {
                    viewModel.updateNotificationPrefs(it, info?.notifyComments ?: true, info?.notifyFollows ?: true, info?.notifyMessages ?: true)
                }
            )
            SettingSwitchCard(
                icon = Icons.Rounded.ChatBubble,
                title = "Comments",
                subtitle = "Notify when someone comments",
                checked = info?.notifyComments ?: true,
                onCheckedChange = {
                    viewModel.updateNotificationPrefs(info?.notifyLikes ?: true, it, info?.notifyFollows ?: true, info?.notifyMessages ?: true)
                }
            )
            SettingSwitchCard(
                icon = Icons.Rounded.PersonAdd,
                title = "Follows & Requests",
                subtitle = "Notify on new followers",
                checked = info?.notifyFollows ?: true,
                onCheckedChange = {
                    viewModel.updateNotificationPrefs(info?.notifyLikes ?: true, info?.notifyComments ?: true, it, info?.notifyMessages ?: true)
                }
            )
            SettingSwitchCard(
                icon = Icons.Rounded.Mail,
                title = "Direct Messages",
                subtitle = "Notify on incoming messages",
                checked = info?.notifyMessages ?: true,
                onCheckedChange = {
                    viewModel.updateNotificationPrefs(info?.notifyLikes ?: true, info?.notifyComments ?: true, info?.notifyFollows ?: true, it)
                }
            )

            Spacer(Modifier.height(4.dp))
            Text("Blocked Accounts (${blockedUsers.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            if (blockedUsers.isEmpty()) {
                Text(
                    "No blocked accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                blockedUsers.forEach { blocked ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("@${blocked.blockedUsername}", modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.unblockUser(blocked.blockedUserId) }) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Account", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogout() }
                    .testTag("settings_logout_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(12.dp))
                    Text("Log Out", style = MaterialTheme.typography.titleSmall)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDeleteDialog = true }
                    .testTag("settings_delete_account_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Delete Account Data",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Data?") },
            text = { Text("This removes your Luma profile and private settings from Firestore and signs you out. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteAccount { ok ->
                        if (ok) onLogout()
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingSwitchCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
            )
        }
    }
}
