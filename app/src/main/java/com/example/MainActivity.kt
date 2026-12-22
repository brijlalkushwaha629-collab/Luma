package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ContentRepository
import com.example.data.MessagingRepository
import com.example.data.PreferencesStore
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ProfileSetupScreen
import com.example.ui.auth.signOut
import com.example.ui.components.EmptyStateCard
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ChatListScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SearchExploreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.theme.LumaTheme
import com.example.ui.theme.PrismGradientBrush
import com.example.viewmodel.LumaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private sealed interface LumaDestination {
    data object Home : LumaDestination
    data class Search(val initialQuery: String = "") : LumaDestination
    data class Create(val mode: String = "POST") : LumaDestination
    data object Reels : LumaDestination
    data class Profile(val userId: String, val isRootTab: Boolean) : LumaDestination
    data object Notifications : LumaDestination
    data object ChatList : LumaDestination
    data class ChatRoom(val conversationId: String) : LumaDestination
    data object Settings : LumaDestination
    data object Admin : LumaDestination
    data class StoryViewer(val ownerId: String) : LumaDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumaRoot()
        }
    }
}

@Composable
private fun LumaRoot() {
    val context = LocalContext.current
    val preferencesStore = remember(context) { PreferencesStore(context.applicationContext) }
    val storedDarkMode by preferencesStore.darkModeFlow.collectAsStateWithLifecycle(initialValue = true)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        LumaTheme(darkTheme = storedDarkMode) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            val viewModel: LumaViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val socialRepo = SocialRepository(db)
                        val contentRepo = ContentRepository(db, socialRepo)
                        val messagingRepo = MessagingRepository(db, socialRepo)
                        LumaViewModel(
                            currentUserId = user.uid,
                            socialRepository = socialRepo,
                            contentRepository = contentRepo,
                            messagingRepository = messagingRepo,
                            preferencesStore = PreferencesStore(app)
                        )
                    }
                }
            )
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            LumaTheme(darkTheme = darkMode) {
                LumaAuthenticatedApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LumaAuthenticatedApp(viewModel: LumaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    when (val state = myProfileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Block,
                    title = "Connection issue",
                    subtitle = state.message,
                    actionLabel = "Sign Out",
                    onAction = { signOut(scope) }
                )
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                ProfileSetupScreen(
                    onSubmit = { username, displayName, bio, website, phone, avatar, onDone ->
                        viewModel.completeOnboarding(username, displayName, bio, website, phone, avatar, onDone)
                    }
                )
            } else if (profile.suspended && !viewModel.isAdmin) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Block,
                        title = "Account Suspended",
                        subtitle = "This Luma account has been suspended by moderation.",
                        actionLabel = "Sign Out",
                        onAction = { signOut(scope) }
                    )
                }
            } else {
                LumaMainScaffold(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onSignOut = { signOut(scope) }
                )
            }
        }
    }
}

@Composable
private fun LumaMainScaffold(
    viewModel: LumaViewModel,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    var current by remember { mutableStateOf<LumaDestination>(LumaDestination.Home) }
    var previousTab by remember { mutableStateOf<LumaDestination>(LumaDestination.Home) }

    val showBottomBar = current is LumaDestination.Home ||
        current is LumaDestination.Search ||
        current is LumaDestination.Create ||
        current is LumaDestination.Reels ||
        (current is LumaDestination.Profile && (current as LumaDestination.Profile).isRootTab)

    val navigateTab: (LumaDestination) -> Unit = { dest ->
        previousTab = dest
        current = dest
    }

    val isReelsActive = current is LumaDestination.Reels

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = if (isReelsActive) Color.Black else MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                LumaBottomNavBar(
                    current = current,
                    darkOverride = isReelsActive,
                    onSelectHome = { navigateTab(LumaDestination.Home) },
                    onSelectSearch = { navigateTab(LumaDestination.Search()) },
                    onSelectCreate = { navigateTab(LumaDestination.Create("POST")) },
                    onSelectReels = { navigateTab(LumaDestination.Reels) },
                    onSelectProfile = { navigateTab(LumaDestination.Profile(viewModel.currentUserId, true)) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
                .then(
                    if (isReelsActive || current is LumaDestination.StoryViewer) Modifier
                    else Modifier.statusBarsPadding()
                )
        ) {
            Crossfade(targetState = current, label = "lumaNav") { dest ->
                when (dest) {
                    is LumaDestination.Home -> HomeFeedScreen(
                        viewModel = viewModel,
                        onOpenNotifications = { current = LumaDestination.Notifications },
                        onOpenChatList = { current = LumaDestination.ChatList },
                        onOpenUserProfile = { uid -> current = LumaDestination.Profile(uid, uid == viewModel.currentUserId) },
                        onOpenStoryViewer = { ownerId -> current = LumaDestination.StoryViewer(ownerId) },
                        onOpenCreateStory = { current = LumaDestination.Create("STORY") },
                        onOpenHashtagSearch = { tag -> navigateTab(LumaDestination.Search("#$tag")) },
                        onOpenCreatePost = { navigateTab(LumaDestination.Create("POST")) }
                    )
                    is LumaDestination.Search -> SearchExploreScreen(
                        initialQuery = dest.initialQuery,
                        viewModel = viewModel,
                        onOpenUserProfile = { uid -> current = LumaDestination.Profile(uid, uid == viewModel.currentUserId) },
                        onOpenReels = { navigateTab(LumaDestination.Reels) }
                    )
                    is LumaDestination.Create -> CreateScreen(
                        initialMode = dest.mode,
                        viewModel = viewModel,
                        onPublished = { publishedMode ->
                            when (publishedMode) {
                                "REEL" -> navigateTab(LumaDestination.Reels)
                                else -> navigateTab(LumaDestination.Home)
                            }
                        }
                    )
                    is LumaDestination.Reels -> ReelsScreen(
                        viewModel = viewModel,
                        onOpenUserProfile = { uid -> current = LumaDestination.Profile(uid, uid == viewModel.currentUserId) },
                        onOpenUploadReel = { current = LumaDestination.Create("REEL") }
                    )
                    is LumaDestination.Profile -> ProfileScreen(
                        targetUserId = dest.userId,
                        isRootTab = dest.isRootTab,
                        viewModel = viewModel,
                        onBack = { current = previousTab },
                        onOpenSettings = { current = LumaDestination.Settings },
                        onOpenAdmin = { current = LumaDestination.Admin },
                        onOpenChat = { convId -> current = LumaDestination.ChatRoom(convId) },
                        onOpenStoryViewer = { ownerId -> current = LumaDestination.StoryViewer(ownerId) }
                    )
                    is LumaDestination.Notifications -> NotificationsScreen(
                        viewModel = viewModel,
                        onBack = { current = LumaDestination.Home },
                        onOpenProfile = { uid -> current = LumaDestination.Profile(uid, uid == viewModel.currentUserId) },
                        onOpenChat = { convId -> current = LumaDestination.ChatRoom(convId) }
                    )
                    is LumaDestination.ChatList -> ChatListScreen(
                        viewModel = viewModel,
                        onBack = { current = LumaDestination.Home },
                        onOpenConversation = { convId -> current = LumaDestination.ChatRoom(convId) }
                    )
                    is LumaDestination.ChatRoom -> ChatRoomScreen(
                        conversationId = dest.conversationId,
                        viewModel = viewModel,
                        onBack = { current = LumaDestination.ChatList }
                    )
                    is LumaDestination.Settings -> SettingsScreen(
                        viewModel = viewModel,
                        onBack = { current = LumaDestination.Profile(viewModel.currentUserId, true) },
                        onLogout = onSignOut
                    )
                    is LumaDestination.Admin -> AdminPanelScreen(
                        viewModel = viewModel,
                        onBack = { current = LumaDestination.Profile(viewModel.currentUserId, true) }
                    )
                    is LumaDestination.StoryViewer -> StoryViewerScreen(
                        ownerId = dest.ownerId,
                        viewModel = viewModel,
                        onClose = { current = previousTab }
                    )
                }
            }
        }
    }
}

@Composable
private fun LumaBottomNavBar(
    current: LumaDestination,
    darkOverride: Boolean,
    onSelectHome: () -> Unit,
    onSelectSearch: () -> Unit,
    onSelectCreate: () -> Unit,
    onSelectReels: () -> Unit,
    onSelectProfile: () -> Unit
) {
    val bgColor = if (darkOverride) Color(0xEE08080F) else MaterialTheme.colorScheme.surface
    val activeColor = if (darkOverride) Color.White else MaterialTheme.colorScheme.primary
    val inactiveColor = if (darkOverride) Color(0xFF9E9FB8) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bgColor,
        tonalElevation = 6.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                color = if (darkOverride) Color(0x33FFFFFF) else MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    label = "Home",
                    selected = current is LumaDestination.Home,
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_home",
                    onClick = onSelectHome
                )
                BottomNavItem(
                    label = "Search",
                    selected = current is LumaDestination.Search,
                    activeIcon = Icons.Rounded.Search,
                    inactiveIcon = Icons.Outlined.Search,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_search",
                    onClick = onSelectSearch
                )
                // Signature Prism Create (+) Button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrismGradientBrush)
                        .clickable(onClick = onSelectCreate)
                        .testTag("nav_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create post",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                BottomNavItem(
                    label = "Reels",
                    selected = current is LumaDestination.Reels,
                    activeIcon = Icons.Rounded.VideoLibrary,
                    inactiveIcon = Icons.Outlined.VideoLibrary,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_reels",
                    onClick = onSelectReels
                )
                BottomNavItem(
                    label = "Profile",
                    selected = current is LumaDestination.Profile && current.isRootTab,
                    activeIcon = Icons.Rounded.Person,
                    inactiveIcon = Icons.Outlined.Person,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    testTag = "nav_profile",
                    onClick = onSelectProfile
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    activeColor: Color,
    inactiveColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .size(width = 58.dp, height = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) activeIcon else inactiveIcon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) activeColor else inactiveColor
        )
    }
}
