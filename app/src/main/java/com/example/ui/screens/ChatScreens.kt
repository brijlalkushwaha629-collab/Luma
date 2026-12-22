package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaUtils
import com.example.data.MessageItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaMediaImage
import com.example.ui.components.VideoPlayerView
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismPurple
import com.example.viewmodel.LumaViewModel

@Composable
fun ChatListScreen(
    viewModel: LumaViewModel,
    onBack: () -> Unit,
    onOpenConversation: (conversationId: String) -> Unit
) {
    BackHandler { onBack() }

    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val otherUsers = remember(users) { users.filter { it.userId != viewModel.currentUserId } }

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
            Text("Messages", style = MaterialTheme.typography.titleLarge)
        }

        // Active / Start New Chat Row
        if (otherUsers.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(otherUsers.take(12), key = { it.userId }) { user ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(66.dp)
                            .clickable {
                                viewModel.openOrStartChat(user) { convId -> onOpenConversation(convId) }
                            }
                    ) {
                        LumaAvatar(
                            avatarData = user.avatarData,
                            username = user.username,
                            size = 52.dp,
                            isOnline = user.online
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = user.username,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (conversations.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "No messages yet",
                subtitle = "Tap any creator above or message someone from their profile to start chatting in real time.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val otherUid = conv.memberUids.firstOrNull { it != viewModel.currentUserId }.orEmpty()
                    val otherName = conv.memberNames[otherUid] ?: "Creator"
                    val otherAvatar = conv.memberAvatars[otherUid].orEmpty()
                    val otherOnline = users.firstOrNull { it.userId == otherUid }?.online == true
                    val unread = (conv.unreadCounts[viewModel.currentUserId] ?: 0L).toInt()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenConversation(conv.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LumaAvatar(
                            avatarData = otherAvatar,
                            username = otherName,
                            size = 52.dp,
                            isOnline = otherOnline
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "@$otherName",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                text = conv.lastMessageText.ifBlank { "Tap to say hi!" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unread > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MediaUtils.formatRelativeTime(conv.lastMessageAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (unread > 0) {
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(PrismPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unread > 9) "9+" else unread.toString(),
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
}

@Composable
fun ChatRoomScreen(
    conversationId: String,
    viewModel: LumaViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val messagesFlow = remember(conversationId) { viewModel.observeMessagesFor(conversationId) }
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val conv = conversations.firstOrNull { it.id == conversationId }
    val otherUid = conv?.memberUids?.firstOrNull { it != viewModel.currentUserId }
        ?: conversationId.split("_").firstOrNull { it != viewModel.currentUserId }.orEmpty()
    val otherUser = users.firstOrNull { it.userId == otherUid }
    val otherName = otherUser?.username ?: conv?.memberNames?.get(otherUid) ?: "creator"
    val otherAvatar = otherUser?.avatarData ?: conv?.memberAvatars?.get(otherUid).orEmpty()

    var messageText by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video")) {
                viewModel.sendMessage(
                    conversationId = conversationId,
                    otherUserId = otherUid,
                    otherUsername = otherName,
                    otherAvatarData = otherAvatar,
                    text = messageText,
                    mediaType = "VIDEO",
                    mediaData = uri.toString()
                )
            } else {
                val dataUri = MediaUtils.compressUriToDataUri(context, uri, maxDimension = 560, quality = 60)
                if (dataUri != null) {
                    viewModel.sendMessage(
                        conversationId = conversationId,
                        otherUserId = otherUid,
                        otherUsername = otherName,
                        otherAvatarData = otherAvatar,
                        text = messageText,
                        mediaType = "IMAGE",
                        mediaData = dataUri
                    )
                }
            }
            messageText = ""
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            viewModel.markConversationRead(conversationId, messages)
        }
    }

    val quickEmojis = listOf("❤️", "🔥", "😂", "😍", "✨", "👏", "🙌")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            LumaAvatar(
                avatarData = otherAvatar,
                username = otherName,
                size = 38.dp,
                isOnline = otherUser?.online == true
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("@$otherName", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (otherUser?.online == true) "Active now" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (otherUser?.online == true) OnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Chat options")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Block @$otherName", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            viewModel.blockUser(otherUid, otherName)
                            onBack()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Report Conversation") },
                        leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                        onClick = { showMenu = false; showReportDialog = true }
                    )
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(
                    message = msg,
                    isMine = msg.senderId == viewModel.currentUserId,
                    otherUid = otherUid
                )
            }
        }

        // Quick Emoji Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(quickEmojis) { emoji ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { messageText += emoji }
                ) {
                    Text(emoji, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                modifier = Modifier.testTag("chat_media_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach photo or video", tint = MaterialTheme.colorScheme.primary)
            }
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it.take(1000) },
                placeholder = { Text("Message...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            IconButton(
                onClick = {
                    if (messageText.isNotBlank()) {
                        val txt = messageText
                        messageText = ""
                        viewModel.sendMessage(
                            conversationId = conversationId,
                            otherUserId = otherUid,
                            otherUsername = otherName,
                            otherAvatarData = otherAvatar,
                            text = txt
                        )
                    }
                },
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (messageText.isNotBlank()) PrismPurple else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showReportDialog) {
        ReportContentDialog(
            title = "Report @$otherName",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                viewModel.reportContent("MESSAGE", conversationId, "Chat with @$otherName", reason)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: MessageItem,
    isMine: Boolean,
    otherUid: String
) {
    val isReadByOther = otherUid in message.readBy
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) PrismPurple else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 270.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (message.mediaType == "STORY_REPLY") {
                    Text(
                        text = "Replied to your story",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                }
                if ((message.mediaType == "IMAGE" || message.mediaType == "STORY_REPLY") && message.mediaData.isNotBlank()) {
                    LumaMediaImage(
                        mediaData = message.mediaData,
                        contentDescription = "Shared photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (message.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                }
                if (message.mediaType == "VIDEO" && message.mediaData.isNotBlank()) {
                    VideoPlayerView(
                        videoUriString = message.mediaData,
                        isPlaying = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (message.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.End).padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = MediaUtils.formatRelativeTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = if (isReadByOther) "Read" else "Sent",
                            tint = if (isReadByOther) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
