package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppRoute
import com.example.data.ChatterRepository
import com.example.data.DirectoryEntry
import com.example.data.MainTab
import com.example.data.UiState
import com.example.data.performSignOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatInfoScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.NewGroupDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.ChatterTheme
import com.example.ui.viewmodel.ChatterViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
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
        ChatterTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedChatterApp(user = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedChatterApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ChatterViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ChatterViewModel(
                    repository = ChatterRepository(db),
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Chatter User",
                    initialEmail = user.email ?: "",
                    initialPhotoUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    val darkOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = darkOverride ?: systemDark

    ChatterTheme(darkTheme = isDark) {
        val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
        val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
        val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
        val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
        val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
        val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
        val callLogsState by viewModel.callLogsState.collectAsStateWithLifecycle()
        val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
        val chatSearchQuery by viewModel.chatSearchQuery.collectAsStateWithLifecycle()
        val chatFilter by viewModel.chatFilter.collectAsStateWithLifecycle()
        val contactSearchQuery by viewModel.contactSearchQuery.collectAsStateWithLifecycle()
        val inChatSearchQuery by viewModel.inChatSearchQuery.collectAsStateWithLifecycle()
        val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }
        var showMenu by remember { mutableStateOf(false) }
        var showNewGroupDialog by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            viewModel.snackbarMessage.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        val directoryList = (directoryState as? UiState.Success)?.data ?: emptyList()
        val conversationsList = (conversationsState as? UiState.Success)?.data ?: emptyList()
        val totalUnread = remember(conversationsList, user.uid) {
            conversationsList.sumOf { it.unreadCountFor(user.uid) }
        }
        val myProfile = (myProfileState as? UiState.Success)?.data

        val handleSignOut: () -> Unit = {
            viewModel.goOfflineBeforeSignOut()
            performSignOut(
                credentialManager = credentialManager,
                scope = scope
            )
        }

        when (val route = currentRoute) {
            is AppRoute.ChatDetail -> {
                val conv = conversationsList.firstOrNull { it.id == route.conversationId }
                if (conv != null) {
                    ChatDetailScreen(
                        conversation = conv,
                        currentUserId = user.uid,
                        directory = directoryList,
                        messagesState = activeMessagesState,
                        replyingTo = replyingTo,
                        inChatSearchQuery = inChatSearchQuery,
                        onInChatSearchChange = viewModel::updateInChatSearchQuery,
                        onBack = { viewModel.navigateBack() },
                        onOpenInfo = { viewModel.navigateTo(AppRoute.ChatInfo(conv.id)) },
                        onSendMessage = { text, type, attName, attUri, voiceSec ->
                            viewModel.sendMessage(conv, text, type, attName, attUri, voiceSec)
                        },
                        onReplySelect = viewModel::setReplyingTo,
                        onToggleReaction = { msg, emoji -> viewModel.toggleReaction(conv.id, msg, emoji) },
                        onToggleStar = { msg -> viewModel.toggleStar(conv.id, msg) },
                        onDeleteMessage = { msg -> viewModel.deleteMessage(conv.id, msg.id) },
                        onMarkRead = { viewModel.markConversationRead(conv) },
                        onLogCall = { callType ->
                            val peerUid = conv.otherMemberUid(user.uid) ?: conv.id
                            val peerPhoto = conv.otherMemberUid(user.uid)?.let { id ->
                                directoryList.firstOrNull { it.userId == id }?.photoUrl
                            }
                            viewModel.logCall(
                                peerId = peerUid,
                                peerName = conv.displayTitle(user.uid),
                                peerPhotoUrl = peerPhoto,
                                conversationId = conv.id,
                                callType = callType,
                                direction = "outgoing",
                                durationSec = 0L
                            )
                        },
                        onNotify = viewModel::notifyMessage
                    )
                } else {
                    LaunchedEffect(route.conversationId) {
                        viewModel.navigateBack()
                    }
                }
            }

            is AppRoute.ChatInfo -> {
                val conv = conversationsList.firstOrNull { it.id == route.conversationId }
                if (conv != null) {
                    ChatInfoScreen(
                        conversation = conv,
                        currentUserId = user.uid,
                        directory = directoryList,
                        onBack = { viewModel.navigateBack() },
                        onTogglePin = { viewModel.togglePin(conv) },
                        onToggleMute = { viewModel.toggleMute(conv) },
                        onUpdateGroup = { title, desc, color, added ->
                            viewModel.updateGroupInfo(conv, title, desc, color, added)
                        },
                        onDeleteConversation = { viewModel.deleteConversation(conv.id) }
                    )
                } else {
                    LaunchedEffect(route.conversationId) { viewModel.navigateBack() }
                }
            }

            is AppRoute.Settings, is AppRoute.StarredMessages -> {
                SettingsScreen(
                    profile = myProfile,
                    fallbackName = viewModel.currentDisplayName(),
                    fallbackEmail = viewModel.currentEmail(),
                    fallbackPhoto = viewModel.currentPhotoUrl(),
                    isDarkTheme = isDark,
                    onToggleDarkTheme = { viewModel.toggleDarkTheme(isDark) },
                    onSaveProfile = { name, about, phone, online ->
                        viewModel.updateProfile(name, about, phone, online)
                    },
                    onSignOut = handleSignOut,
                    onBack = { viewModel.navigateBack() }
                )
            }

            is AppRoute.Home -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (currentTab) {
                                            MainTab.CHATS -> stringResource(R.string.app_name)
                                            MainTab.UPDATES -> stringResource(R.string.nav_updates)
                                            MainTab.CALLS -> stringResource(R.string.nav_calls)
                                            MainTab.CONTACTS -> stringResource(R.string.nav_contacts)
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (currentTab == MainTab.CHATS) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                actions = {
                                    IconButton(
                                        onClick = { showNewGroupDialog = true },
                                        modifier = Modifier.testTag("top_new_group_button")
                                    ) {
                                        Icon(Icons.Rounded.GroupAdd, contentDescription = "New group")
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showMenu = true },
                                            modifier = Modifier.testTag("top_menu_button")
                                        ) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                                        }
                                        DropdownMenu(
                                            expanded = showMenu,
                                            onDismissRequest = { showMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.new_group)) },
                                                leadingIcon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null) },
                                                onClick = {
                                                    showMenu = false
                                                    showNewGroupDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.message_yourself)) },
                                                leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, contentDescription = null) },
                                                onClick = {
                                                    showMenu = false
                                                    viewModel.openSelfChat()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.settings_title)) },
                                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                                onClick = {
                                                    showMenu = false
                                                    viewModel.navigateTo(AppRoute.Settings)
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        },
                        floatingActionButton = {
                            if (currentTab == MainTab.CHATS) {
                                FloatingActionButton(
                                    onClick = { viewModel.selectTab(MainTab.CONTACTS) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.testTag("chats_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddComment,
                                        contentDescription = "New chat",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    unreadChats = totalUnread
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    unreadChats = totalUnread
                                                )
                                            },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MainTab.CHATS -> ChatsScreen(
                                        currentUserId = user.uid,
                                        conversationsState = conversationsState,
                                        directory = directoryList,
                                        searchQuery = chatSearchQuery,
                                        selectedFilter = chatFilter,
                                        onSearchChange = viewModel::updateChatSearchQuery,
                                        onFilterChange = viewModel::updateChatFilter,
                                        onConversationClick = { conv ->
                                            viewModel.navigateTo(AppRoute.ChatDetail(conv.id))
                                        },
                                        onTogglePin = viewModel::togglePin,
                                        onToggleMute = viewModel::toggleMute,
                                        onDeleteConversation = { viewModel.deleteConversation(it.id) },
                                        onOpenSelfChat = viewModel::openSelfChat,
                                        onCreateGroupClick = { showNewGroupDialog = true }
                                    )

                                    MainTab.UPDATES -> UpdatesScreen(
                                        currentUserId = user.uid,
                                        currentUserName = viewModel.currentDisplayName(),
                                        currentUserPhoto = viewModel.currentPhotoUrl(),
                                        statusesState = statusesState,
                                        onPostStatus = { text, bgIndex ->
                                            viewModel.postStatus(text, bgIndex) {}
                                        },
                                        onMarkViewed = viewModel::markStatusViewed,
                                        onDeleteStatus = viewModel::deleteStatus,
                                        onMessageAuthor = { authorId, authorName ->
                                            val peer = directoryList.firstOrNull { it.userId == authorId }
                                                ?: DirectoryEntry(userId = authorId, displayName = authorName)
                                            viewModel.openDirectChat(peer)
                                        }
                                    )

                                    MainTab.CALLS -> CallsScreen(
                                        currentUserId = user.uid,
                                        callsState = callLogsState,
                                        directory = directoryList,
                                        onLogCall = { peerId, peerName, photoUrl, type, dir, sec ->
                                            viewModel.logCall(
                                                peerId = peerId,
                                                peerName = peerName,
                                                peerPhotoUrl = photoUrl,
                                                callType = type,
                                                direction = dir,
                                                durationSec = sec
                                            )
                                        },
                                        onDeleteCall = viewModel::deleteCallLog,
                                        onOpenCallConversation = { convId ->
                                            viewModel.navigateTo(AppRoute.ChatDetail(convId))
                                        }
                                    )

                                    MainTab.CONTACTS -> ContactsScreen(
                                        currentUserId = user.uid,
                                        directoryState = directoryState,
                                        searchQuery = contactSearchQuery,
                                        onSearchChange = viewModel::updateContactSearchQuery,
                                        onSelectContact = viewModel::openDirectChat,
                                        onOpenSelfChat = viewModel::openSelfChat,
                                        onCreateGroupClick = { showNewGroupDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showNewGroupDialog) {
            NewGroupDialog(
                currentUserId = user.uid,
                directory = directoryList,
                onDismiss = { showNewGroupDialog = false },
                onCreate = { title, desc, color, members ->
                    viewModel.createGroup(title, desc, color, members) {
                        showNewGroupDialog = false
                    }
                }
            )
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: MainTab,
    selected: Boolean,
    unreadChats: Int
) {
    val icon = when (tab) {
        MainTab.CHATS -> if (selected) Icons.Filled.Chat else Icons.Outlined.ChatBubbleOutline
        MainTab.UPDATES -> if (selected) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge
        MainTab.CALLS -> if (selected) Icons.Filled.Call else Icons.Outlined.Call
        MainTab.CONTACTS -> if (selected) Icons.Filled.People else Icons.Outlined.PeopleOutline
    }
    if (tab == MainTab.CHATS && unreadChats > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (unreadChats > 99) "99+" else unreadChats.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
