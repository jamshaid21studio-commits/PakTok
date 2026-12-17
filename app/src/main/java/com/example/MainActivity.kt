package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.PakTokRepository
import com.example.data.model.FeedPost
import com.example.data.model.FeedTab
import com.example.data.model.UserProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.feed.FeedScreen
import com.example.ui.live.LiveStreamScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.sheets.AccountEditSheet
import com.example.ui.sheets.CommentsSheet
import com.example.ui.sheets.GiftSheet
import com.example.ui.sheets.NotificationsScreen
import com.example.ui.sheets.PrivacySheet
import com.example.ui.sheets.SearchVideosSheet
import com.example.ui.sheets.SoundsLibrarySheet
import com.example.ui.sheets.UploadVideoSheet
import com.example.ui.sheets.WalletWithdrawSheet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PakCrimson
import com.example.ui.theme.PakCyan
import com.example.ui.theme.PakGold
import com.example.ui.theme.PakTokTheme
import com.example.ui.viewmodel.PakTokViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PakTokTheme {
                AppContent()
            }
        }
    }
}

private enum class ActiveSheet {
    NONE,
    ACCOUNT,
    PRIVACY,
    SOUNDS,
    UPLOAD,
    WALLET,
    GIFT,
    COMMENTS,
    SEARCH,
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var pendingPhoneNumber by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { phone ->
                pendingPhoneNumber = phone
                currentUser = auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            PakTokAuthenticatedShell(
                currentUserId = user.uid,
                authDisplayName = user.displayName,
                initialPhoneNumber = pendingPhoneNumber,
            )
        }
    }
}

@Composable
private fun PakTokAuthenticatedShell(
    currentUserId: String,
    authDisplayName: String?,
    initialPhoneNumber: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PakTokViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PakTokViewModel(
                    repository = PakTokRepository(db),
                    currentUserId = currentUserId,
                    authDisplayName = authDisplayName,
                    initialPhoneNumber = initialPhoneNumber,
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val feedPosts by viewModel.feedPosts.collectAsStateWithLifecycle()
    val allFeedPosts by viewModel.allFeedPosts.collectAsStateWithLifecycle()
    val selectedFeedTab by viewModel.selectedFeedTab.collectAsStateWithLifecycle()
    val userVideos by viewModel.userVideosState.collectAsStateWithLifecycle()
    val comments by viewModel.commentsState.collectAsStateWithLifecycle()
    val transactions by viewModel.transactionsState.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val selectedUploadSound by viewModel.selectedUploadSound.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(pageCount = { feedPosts.size })
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var commentsPost by remember { mutableStateOf<FeedPost?>(null) }
    var showProfile by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLive by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
    val pauseFeedPlayback = activeSheet != ActiveSheet.NONE ||
        showProfile ||
        showNotifications ||
        showLive ||
        drawerState.isOpen

    // Creator Settings Drawer is opened from Profile's top-right menu (not the TikTok feed top bar)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = showProfile || drawerState.isOpen,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    PakTokDrawerContent(
                        profile = profile,
                        onOpenAccount = {
                            scope.launch { drawerState.close() }
                            activeSheet = ActiveSheet.ACCOUNT
                        },
                        onOpenPrivacy = {
                            scope.launch { drawerState.close() }
                            activeSheet = ActiveSheet.PRIVACY
                        },
                        onOpenSounds = {
                            scope.launch { drawerState.close() }
                            activeSheet = ActiveSheet.SOUNDS
                        },
                        onOpenWallet = {
                            scope.launch { drawerState.close() }
                            activeSheet = ActiveSheet.WALLET
                        },
                        onDailyReward = {
                            scope.launch { drawerState.close() }
                            viewModel.claimDailyReward()
                        },
                        onGoLive = {
                            scope.launch { drawerState.close() }
                            showProfile = false
                            showLive = true
                        },
                        onOpenUpload = {
                            scope.launch { drawerState.close() }
                            activeSheet = ActiveSheet.UPLOAD
                        },
                        onSignOut = {
                            scope.launch {
                                drawerState.close()
                                showProfile = false
                                showNotifications = false
                                signOutUser(credentialManager, scope)
                            }
                        },
                        onCloseDrawer = {
                            scope.launch { drawerState.close() }
                        },
                    )
                }
            },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
                    if (profileState is UiState.Loading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PakCrimson)
                        }
                    } else {
                        FeedScreen(
                            posts = feedPosts,
                            pagerState = pagerState,
                            selectedFeedTab = selectedFeedTab,
                            unreadNotificationsCount = unreadNotificationsCount,
                            soundEnabled = soundEnabled,
                            pausePlayback = pauseFeedPlayback,
                            privacyDownloadAllowed = profile.privacyDownloadAllowed,
                            onSelectFeedTab = { tab -> viewModel.selectFeedTab(tab) },
                            onEnableSound = { viewModel.enableSound() },
                            onToggleSound = { viewModel.toggleSound() },
                            onOpenSearch = { activeSheet = ActiveSheet.SEARCH },
                            onOpenUpload = { activeSheet = ActiveSheet.UPLOAD },
                            onOpenNotifications = { showNotifications = true },
                            onOpenProfile = { showProfile = true },
                            onOpenSounds = { activeSheet = ActiveSheet.SOUNDS },
                            onGoLive = { showLive = true },
                            onLike = { post -> viewModel.likePost(post, forceDoubleTap = false) },
                            onDoubleTapLike = { post -> viewModel.likePost(post, forceDoubleTap = true) },
                            onOpenComments = { post ->
                                commentsPost = post
                                activeSheet = ActiveSheet.COMMENTS
                            },
                            onOpenGift = { activeSheet = ActiveSheet.GIFT },
                            onNotify = { msg -> viewModel.showToast(msg) },
                        )
                    }

                    if (showNotifications) {
                        NotificationsScreen(
                            notifications = notifications,
                            coins = profile.coins,
                            onMarkAllRead = { viewModel.markNotificationsRead() },
                            onOpenWallet = {
                                showNotifications = false
                                activeSheet = ActiveSheet.WALLET
                            },
                            onClose = { showNotifications = false },
                        )
                    }

                    if (showProfile) {
                        ProfileScreen(
                            profile = profile,
                            userVideos = userVideos,
                            onEditProfile = { activeSheet = ActiveSheet.ACCOUNT },
                            onOpenWallet = { activeSheet = ActiveSheet.WALLET },
                            onOpenCreatorMenu = { scope.launch { drawerState.open() } },
                            onOpenVideoIndex = { index ->
                                showProfile = false
                                viewModel.selectFeedTab(FeedTab.FOR_YOU)
                                scope.launch {
                                    if (index in allFeedPosts.indices) {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                            },
                            onClose = { showProfile = false },
                        )
                    }

                    if (showLive) {
                        LiveStreamScreen(
                            onAddLiveGift = { amount -> viewModel.addLiveGift(amount) },
                            onEndLive = { earned ->
                                showLive = false
                                viewModel.showToast("Live Khatam! Is session me $earned Coins kamaye")
                            },
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .safeDrawingPadding()
                            .padding(top = 56.dp, start = 16.dp, end = 16.dp),
                    )
                }
            }
        }
    }

    when (activeSheet) {
        ActiveSheet.NONE -> Unit
        ActiveSheet.ACCOUNT -> AccountEditSheet(
            profile = profile,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = { name, handle, phone, method, number, bio ->
                viewModel.saveAccount(name, handle, phone, method, number, bio) {
                    activeSheet = ActiveSheet.NONE
                }
            },
        )
        ActiveSheet.PRIVACY -> PrivacySheet(
            profile = profile,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = { vis, comm, dl, gifts, msg, priv ->
                viewModel.savePrivacy(vis, comm, dl, gifts, msg, priv) {
                    activeSheet = ActiveSheet.NONE
                }
            },
        )
        ActiveSheet.SOUNDS -> SoundsLibrarySheet(
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSelectSoundForUpload = { label ->
                viewModel.selectSoundForUpload(label)
                activeSheet = ActiveSheet.UPLOAD
                viewModel.showToast("Sound select: $label")
            },
            onNotify = { msg -> viewModel.showToast(msg) },
        )
        ActiveSheet.UPLOAD -> UploadVideoSheet(
            selectedSound = selectedUploadSound,
            onSelectSound = { viewModel.selectSoundForUpload(it) },
            onOpenSoundsLibrary = { activeSheet = ActiveSheet.SOUNDS },
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onUpload = { title, tags, sound, uri ->
                viewModel.uploadNewVideo(title, tags, sound, uri) {
                    activeSheet = ActiveSheet.NONE
                    scope.launch { pagerState.animateScrollToPage(0) }
                }
            },
            onNotify = { msg -> viewModel.showToast(msg) },
        )
        ActiveSheet.WALLET -> WalletWithdrawSheet(
            profile = profile,
            transactions = transactions,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onBuyCoins = { amount -> viewModel.buyCoins(amount) },
            onWithdraw = {
                viewModel.withdrawCoins(
                    onNeedAccount = { activeSheet = ActiveSheet.ACCOUNT },
                    onSuccess = { activeSheet = ActiveSheet.NONE },
                )
            },
            onOpenAccount = { activeSheet = ActiveSheet.ACCOUNT },
        )
        ActiveSheet.GIFT -> GiftSheet(
            coins = profile.coins,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSendGift = { gift ->
                viewModel.sendGift(gift) {
                    activeSheet = ActiveSheet.NONE
                }
            },
        )
        ActiveSheet.COMMENTS -> {
            val post = commentsPost
            if (post != null) {
                val livePost = allFeedPosts.firstOrNull { it.id == post.id } ?: post
                CommentsSheet(
                    post = livePost,
                    comments = comments,
                    commentsPrivacy = profile.privacyComments,
                    onDismiss = { activeSheet = ActiveSheet.NONE },
                    onSubmitComment = { txt -> viewModel.postComment(livePost, txt) },
                )
            }
        }
        ActiveSheet.SEARCH -> SearchVideosSheet(
            posts = allFeedPosts,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onJumpToPost = { index ->
                activeSheet = ActiveSheet.NONE
                viewModel.selectFeedTab(FeedTab.FOR_YOU)
                scope.launch {
                    if (index in allFeedPosts.indices) {
                        pagerState.animateScrollToPage(index)
                    }
                }
            },
        )
    }
}

@Composable
private fun PakTokDrawerContent(
    profile: UserProfile,
    onOpenAccount: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenWallet: () -> Unit,
    onDailyReward: () -> Unit,
    onGoLive: () -> Unit,
    onOpenUpload: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = ObsidianSurface,
        drawerContentColor = Color.White,
        modifier = Modifier.width(296.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White)) { append("Creator ") }
                    withStyle(SpanStyle(color = PakCrimson)) { append("Settings") }
                },
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )

            DrawerMenuItem(Icons.Rounded.AccountCircle, "Mera Account - Name / Phone", PakCyan, onOpenAccount)
            DrawerMenuItem(Icons.Rounded.Lock, "Privacy Setting", Color.White, onOpenPrivacy)
            DrawerMenuItem(Icons.Rounded.MusicNote, "ALL Sounds - Naat / Qawali / Songs", PakCyan, onOpenSounds)
            DrawerMenuItem(Icons.Rounded.AccountBalanceWallet, "Mera Wallet - Rs.${profile.coins}", PakGold, onOpenWallet)
            DrawerMenuItem(Icons.Rounded.CardGiftcard, "Daily Reward - 50 Coins", PakGold, onDailyReward)
            DrawerMenuItem(Icons.Rounded.Payments, "Withdraw - Apne Number Pe", PakGold, onOpenWallet)
            DrawerMenuItem(Icons.Rounded.MonetizationOn, "Coins Khareedo", PakGold, onOpenWallet)
            DrawerMenuItem(Icons.Rounded.Videocam, "LIVE Jao", PakCrimson, onGoLive)
            DrawerMenuItem(Icons.Rounded.CloudUpload, "Video Upload", PakCyan, onOpenUpload)

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = ObsidianBorder)
            Spacer(modifier = Modifier.height(6.dp))

            DrawerMenuItem(Icons.AutoMirrored.Rounded.Logout, "Sign Out", PakCrimson, onSignOut)
            DrawerMenuItem(Icons.Rounded.Close, "Band Karo", Color.White, onCloseDrawer)
        }
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        },
        icon = { Icon(imageVector = icon, contentDescription = null, tint = tint) },
        selected = false,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = ObsidianElevated,
            unselectedTextColor = Color.White,
        ),
    )
}
