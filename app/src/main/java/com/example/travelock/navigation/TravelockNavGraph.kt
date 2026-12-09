package com.example.travelock.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.travelock.data.mock.MockLocations
import com.example.travelock.data.mock.MockSessionState
import com.example.travelock.data.mock.MockUsers
import com.example.travelock.ui.theme.ThemeMode
import com.example.travelock.ui.auth.AuthEntry
import com.example.travelock.ui.auth.AuthPage
import com.example.travelock.ui.viewmodel.AuthViewModel
import com.example.travelock.data.model.ProfileOnboardingState
import com.example.travelock.data.model.User
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.travelock.ui.components.BottomNavBar
import com.example.travelock.ui.components.BottomNavTab
import com.example.travelock.ui.components.TravelockTopAppBar
import com.example.travelock.ui.screens.feed.FeedScreen
import com.example.travelock.ui.screens.friends.FriendsScreen
import com.example.travelock.ui.screens.main.MainScreen
import com.example.travelock.ui.screens.map.MapScreen
import com.example.travelock.ui.screens.notifications.NotificationsScreen
import com.example.travelock.ui.screens.profile.EditProfileScreen
import com.example.travelock.ui.screens.profile.FriendProfileScreen
import com.example.travelock.ui.screens.profile.ProfileScreen
import com.example.travelock.ui.viewmodel.FriendProfileViewModel
import com.example.travelock.ui.viewmodel.FriendsViewModel
import com.example.travelock.ui.viewmodel.LocationViewModel
import com.example.travelock.ui.viewmodel.NotificationViewModel
import com.example.travelock.ui.viewmodel.ProfileViewModel
import com.example.travelock.ui.visit.VisitFlowHost
import com.example.travelock.ui.visit.rememberVisitFlowController
import com.example.travelock.ui.share.rememberSharePostFactory
import com.example.travelock.data.model.Post
import kotlinx.coroutines.launch

/**
    * Root Navigation & Scaffold Shell for Travelock separating the Unauthenticated Flow
    * (Landing, Login, Register) from the Authenticated Flow (Scaffold with TopAppBar + BottomNavBar).
 */
@Composable
fun TravelockNavGraph(
    currentThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    locationViewModel: LocationViewModel,
    authViewModel: AuthViewModel = viewModel(),
    profileViewModel: ProfileViewModel = viewModel(),
    notificationViewModel: NotificationViewModel = viewModel(),
    friendsViewModel: FriendsViewModel = viewModel(),
    friendProfileViewModel: FriendProfileViewModel = viewModel(),
) {
    val authState by authViewModel.flow.state.collectAsState()
    val ready = authState.onboarding as? ProfileOnboardingState.Ready
    val loggedInUser = ready?.user
    val displayUser = ready?.let {
        User(it.user.userId, it.profile.username, it.profile.name, it.user.email.orEmpty(),
            it.profile.profileImage, it.profile.createdAt)
    }
    val activeLocationId by MockSessionState.activeLocationId.collectAsState()

    var currentMainRoute by remember { mutableStateOf(BottomNavTab.HOME.route) }
    var selectedFriendId by remember { mutableStateOf<String?>(null) }
    var friendProfileReturnRoute by remember { mutableStateOf(BottomNavTab.HOME.route) }

    LaunchedEffect(loggedInUser?.userId, displayUser) {
        profileViewModel.syncWithAuthUser(displayUser)
        notificationViewModel.syncWithAuthUser(loggedInUser?.userId)
        friendsViewModel.syncWithAuthUser(loggedInUser?.userId)
        if (loggedInUser == null) {
            friendProfileViewModel.clear()
        }
    }

    if (authState.page != AuthPage.READY) {
        AuthEntry(authViewModel.flow, authState)
        return
    }

    LaunchedEffect(loggedInUser?.userId) {
        currentMainRoute = BottomNavTab.HOME.route
        selectedFriendId = null
    }

    val scope = rememberCoroutineScope()
    val profileUiState by profileViewModel.uiState.collectAsState()
    val editProfileUiState by profileViewModel.editState.collectAsState()
    val notificationsUiState by notificationViewModel.uiState.collectAsState()
    val friendsUiState by friendsViewModel.uiState.collectAsState()
    val friendProfileUiState by friendProfileViewModel.uiState.collectAsState()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val visitController = rememberVisitFlowController(checkNotNull(loggedInUser).userId)
    val mapStateHolder = key(loggedInUser.userId) { rememberSaveableStateHolder() }
    val sharePostFactory = rememberSharePostFactory(loggedInUser.userId)
    var feedPostToView by remember(loggedInUser.userId) { mutableStateOf<Post?>(null) }
    val googleSignIn = remember(context) { com.example.travelock.ui.auth.GoogleAccountSignIn(context) }
    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(authState.error) {
        authState.error?.let { snackbarHost.showSnackbar(it) }
    }
    LaunchedEffect(notificationsUiState.snackbarMessage) {
        notificationsUiState.snackbarMessage?.let { message ->
            snackbarHost.showSnackbar(message)
            notificationViewModel.clearSnackbarMessage()
        }
    }
    LaunchedEffect(friendsUiState.snackbarMessage) {
        friendsUiState.snackbarMessage?.let { message ->
            snackbarHost.showSnackbar(message)
            friendsViewModel.clearSnackbarMessage()
        }
    }
    DisposableEffect(lifecycleOwner, loggedInUser.userId, currentMainRoute) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                when (currentMainRoute) {
                    "notifications" -> notificationViewModel.loadNotifications(forceRefresh = true)
                    "friends" -> {
                        notificationViewModel.refreshUnreadCount()
                        friendsViewModel.loadFriends(forceRefresh = true)
                    }
                    BottomNavTab.PROFILE.route -> {
                        notificationViewModel.refreshUnreadCount()
                        friendsViewModel.refreshIncomingCount()
                    }
                    else -> notificationViewModel.refreshUnreadCount()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentLocation by
    locationViewModel.currentLocation.collectAsState()

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                locationViewModel.refreshLocation()
            }
        }

    LaunchedEffect(Unit) {

        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {

            locationViewModel.refreshLocation()

        } else {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // ── Authenticated Flow (Scaffold + TopBar + BottomNavBar T-01) ─────────────
    val activeLocationName = remember(activeLocationId) {
        MockLocations.allLocations.find { it.locationId == activeLocationId }?.name
    }
    val unreadCount = notificationsUiState.unreadCount
    val isSubScreen = currentMainRoute in listOf("notifications", "edit_profile", "friend_profile", "friends")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TravelockTopAppBar(
                title = when (currentMainRoute) {
                    BottomNavTab.HOME.route -> "Travelock"
                    BottomNavTab.FEED.route -> "Feed"
                    BottomNavTab.MAP.route -> "Map"
                    BottomNavTab.PROFILE.route -> "My Profile"
                    "notifications" -> "Notifications"
                    "edit_profile" -> "Edit Profile"
                    "friends" -> "Friends"
                    "friend_profile" -> "Traveler Profile"
                    else -> "Travelock"
                },
                activeLocationName = activeLocationName.takeUnless { currentMainRoute == BottomNavTab.MAP.route },
                unreadNotificationCount = unreadCount,
                currentThemeMode = currentThemeMode,
                onThemeModeChange = onThemeModeChange,
                onNotificationsClick = {
                    currentMainRoute = "notifications"
                    notificationViewModel.loadNotifications(forceRefresh = true)
                },
                showBackButton = isSubScreen,
                onBackClick = {
                    when (currentMainRoute) {
                        "friends" -> {
                            currentMainRoute = BottomNavTab.PROFILE.route
                            profileViewModel.loadProfile(forceRefresh = true)
                            friendsViewModel.refreshIncomingCount()
                        }
                        "friend_profile" -> {
                            currentMainRoute = friendProfileReturnRoute
                            if (friendProfileReturnRoute == "friends") {
                                friendsViewModel.loadFriends(forceRefresh = true)
                            }
                        }
                        "edit_profile" -> currentMainRoute = BottomNavTab.PROFILE.route
                        else -> currentMainRoute = BottomNavTab.HOME.route
                    }
                }
            )
        },
        bottomBar = {
            BottomNavBar(
                currentRoute = currentMainRoute,
                onTabSelected = { tab ->
                    currentMainRoute = tab.route
                    if (tab == BottomNavTab.PROFILE) {
                        profileViewModel.loadProfile(forceRefresh = true)
                        friendsViewModel.refreshIncomingCount()
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            VisitFlowHost(visitController, shareFactory = sharePostFactory,
                onViewInFeed = { post -> feedPostToView = post; currentMainRoute = BottomNavTab.FEED.route }) { visitActions ->
                when (currentMainRoute) {
                    BottomNavTab.HOME.route -> MainScreen(
                        currentLocation = currentLocation,
                        visitActions = visitActions,
                    )

                    BottomNavTab.FEED.route -> key(loggedInUser.userId) {
                        FeedScreen(
                            sharedPost = feedPostToView,
                            onSharedPostOpened = { feedPostToView = null },
                            onPostActionMessage = { snackbarHost.showSnackbar(it) },
                            currentUserId = loggedInUser.userId,
                            onOpenUserProfile = { userId ->
                                if (userId == loggedInUser.userId) {
                                    currentMainRoute = BottomNavTab.PROFILE.route
                                } else {
                                    selectedFriendId = userId
                                    friendProfileReturnRoute = BottomNavTab.HOME.route
                                    friendProfileViewModel.loadFriend(userId, forceRefresh = true)
                                    currentMainRoute = "friend_profile"
                                }
                            }
                        )
                    }

                    BottomNavTab.MAP.route -> mapStateHolder.SaveableStateProvider(BottomNavTab.MAP.route) {
                        MapScreen(
                            userId = loggedInUser.userId,
                            visitActions = visitActions,
                            locationViewModel = locationViewModel,
                        )
                    }

                    BottomNavTab.PROFILE.route -> ProfileScreen(
                        uiState = profileUiState,
                        currentThemeMode = currentThemeMode,
                        onThemeModeChange = onThemeModeChange,
                        onEditProfileClick = {
                            profileViewModel.startEditing()
                            currentMainRoute = "edit_profile"
                        },
                        onOpenFriendsClick = {
                            currentMainRoute = "friends"
                            friendsViewModel.loadFriends(forceRefresh = true)
                        },
                        onLogoutClick = {
                            profileViewModel.syncWithAuthUser(null)
                            notificationViewModel.syncWithAuthUser(null)
                            friendsViewModel.syncWithAuthUser(null)
                            friendProfileViewModel.clear()
                            authViewModel.flow.logout { googleSignIn.clearCredentialState() }
                        },
                        incomingFriendRequestCount = friendsUiState.incomingRequestCount,
                        onRefresh = {
                            profileViewModel.loadProfile(forceRefresh = true)
                            friendsViewModel.refreshIncomingCount()
                        },
                        onOpenDestination = { destination -> visitActions.onOpenDestination(destination, true) },
                        allowProfileEditing = true
                    )

                    "friends" -> FriendsScreen(
                        uiState = friendsUiState,
                        onRefresh = { friendsViewModel.loadFriends(forceRefresh = true) },
                        onSearchQueryChange = friendsViewModel::onSearchQueryChange,
                        onSendFriendRequest = friendsViewModel::sendFriendRequest,
                        onOpenFriendProfile = { userId ->
                            selectedFriendId = userId
                            friendProfileReturnRoute = "friends"
                            friendProfileViewModel.loadFriend(userId, forceRefresh = true)
                            currentMainRoute = "friend_profile"
                        },
                        onAcceptRequest = { friendshipId ->
                            friendsViewModel.respondToRequest(
                                friendshipId = friendshipId,
                                accept = true,
                                onCompleted = {
                                    notificationViewModel.refreshUnreadCount()
                                    profileViewModel.loadProfile(forceRefresh = true)
                                },
                            )
                        },
                        onDeclineRequest = { friendshipId ->
                            friendsViewModel.respondToRequest(
                                friendshipId = friendshipId,
                                accept = false,
                                onCompleted = {
                                    notificationViewModel.refreshUnreadCount()
                                },
                            )
                        },
                        onRequestRemoveFriend = friendsViewModel::requestRemoveFriend,
                        onConfirmRemoveFriend = {
                            friendsViewModel.confirmRemoveFriend(
                                onRemoved = {
                                    profileViewModel.loadProfile(forceRefresh = true)
                                },
                            )
                        },
                        onDismissRemoveFriend = friendsViewModel::dismissRemoveFriend,
                    )

                    "edit_profile" -> EditProfileScreen(
                        editState = editProfileUiState,
                        currentUser = profileUiState.toDisplayUser(),
                        onUsernameChange = profileViewModel::onUsernameChange,
                        onFullNameChange = profileViewModel::onFullNameChange,
                        onImageChange = profileViewModel::onImageChange,
                        onSave = {
                            profileViewModel.saveProfile(context) {
                                currentMainRoute = BottomNavTab.PROFILE.route
                                scope.launch {
                                    snackbarHost.showSnackbar("Profile updated")
                                }
                            }
                        },
                        onCancel = { currentMainRoute = BottomNavTab.PROFILE.route }
                    )

                    "friend_profile" -> {
                        val targetFriendId = selectedFriendId ?: MockUsers.amir.userId
                        LaunchedEffect(targetFriendId) {
                            friendProfileViewModel.loadFriend(targetFriendId)
                        }
                        FriendProfileScreen(
                            uiState = friendProfileUiState,
                            onRefresh = { friendProfileViewModel.loadFriend(targetFriendId, forceRefresh = true) },
                        )
                    }

                    "notifications" -> NotificationsScreen(
                        uiState = notificationsUiState,
                        onRefresh = { notificationViewModel.loadNotifications(forceRefresh = true) },
                        onMarkAllAsRead = { notificationViewModel.markAllAsRead() },
                        onNotificationClick = { item ->
                            val notif = item.notification
                            when {
                                item.isPostNotification -> {
                                    notificationViewModel.openPostNotification(notif) { post ->
                                        feedPostToView = post
                                        currentMainRoute = BottomNavTab.FEED.route
                                    }
                                }
                                notif.type == "friend_request" -> {
                                    notificationViewModel.markAsRead(notif.notificationId)
                                    selectedFriendId = notif.senderId
                                    friendProfileReturnRoute = BottomNavTab.HOME.route
                                    friendProfileViewModel.loadFriend(notif.senderId, forceRefresh = true)
                                    currentMainRoute = "friend_profile"
                                }
                                else -> {
                                    notificationViewModel.markAsRead(notif.notificationId)
                                }
                            }
                        },
                        onAcceptFriendRequest = { item ->
                            item.notification.friendshipId?.let { friendshipId ->
                                notificationViewModel.respondToFriendRequest(
                                    notificationId = item.notification.notificationId,
                                    friendshipId = friendshipId,
                                    accept = true,
                                )
                            }
                        },
                        onDeclineFriendRequest = { item ->
                            item.notification.friendshipId?.let { friendshipId ->
                                notificationViewModel.respondToFriendRequest(
                                    notificationId = item.notification.notificationId,
                                    friendshipId = friendshipId,
                                    accept = false,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
