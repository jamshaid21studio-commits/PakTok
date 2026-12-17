package com.example.ui.feed

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.data.model.FeedPost
import com.example.data.model.FeedTab
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PakCrimson
import com.example.ui.theme.PakCyan
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    posts: List<FeedPost>,
    pagerState: PagerState,
    selectedFeedTab: FeedTab,
    unreadNotificationsCount: Int,
    soundEnabled: Boolean,
    pausePlayback: Boolean,
    privacyDownloadAllowed: Boolean,
    onSelectFeedTab: (FeedTab) -> Unit,
    onEnableSound: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSounds: () -> Unit,
    onGoLive: () -> Unit,
    onLike: (FeedPost) -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onOpenGift: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (!pausePlayback && posts.isNotEmpty()) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(soundEnabled, exoPlayer) {
        exoPlayer.volume = if (soundEnabled) 1f else 0f
    }

    val currentPost = posts.getOrNull(pagerState.settledPage)
    LaunchedEffect(currentPost?.id, currentPost?.videoUri, pausePlayback, posts.isEmpty()) {
        if (currentPost != null) {
            val currentMediaUri = exoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentMediaUri != currentPost.videoUri) {
                exoPlayer.setMediaItem(MediaItem.fromUri(currentPost.videoUri))
                exoPlayer.prepare()
            }
            if (pausePlayback) {
                exoPlayer.pause()
            } else {
                exoPlayer.playWhenReady = true
            }
        } else {
            exoPlayer.pause()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            PakTokBottomBar(
                selectedTab = selectedFeedTab,
                unreadNotificationsCount = unreadNotificationsCount,
                onHome = {
                    if (selectedFeedTab == FeedTab.FRIENDS) {
                        onSelectFeedTab(FeedTab.FOR_YOU)
                    } else if (posts.isNotEmpty()) {
                        scope.launch { pagerState.animateScrollToPage(0) }
                    }
                },
                onFriends = { onSelectFeedTab(FeedTab.FRIENDS) },
                onUpload = onOpenUpload,
                onNotifications = onOpenNotifications,
                onProfile = onOpenProfile,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (posts.isNotEmpty()) {
                VerticalPager(
                    state = pagerState,
                    key = { idx -> posts.getOrNull(idx)?.id ?: idx },
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    val post = posts[pageIndex]
                    val isActive = pageIndex == pagerState.settledPage && !pausePlayback
                    VideoPlayerCard(
                        post = post,
                        isActive = isActive,
                        soundEnabled = soundEnabled,
                        exoPlayer = exoPlayer,
                        onEnableSound = onEnableSound,
                        onLike = { onLike(post) },
                        onDoubleTapLike = { onDoubleTapLike(post) },
                        onComment = { onOpenComments(post) },
                        onGift = onOpenGift,
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Dekho ${post.creatorHandle} ki video PakTok pe: ${post.title} ${post.hashtags}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share PakTok Video"))
                        },
                        onSave = {
                            if (!privacyDownloadAllowed) {
                                onNotify("Download band hai (Privacy Setting check karo)")
                            } else {
                                onNotify("Video save ho rahi hai: ${post.title}")
                            }
                        },
                        onFollow = {},
                        onOpenProfile = onOpenProfile,
                    )
                }
            } else {
                FeedEmptyState(
                    selectedTab = selectedFeedTab,
                    onUpload = onOpenUpload,
                    onGoLive = onGoLive,
                    onOpenSounds = onOpenSounds,
                    onSwitchToForYou = { onSelectFeedTab(FeedTab.FOR_YOU) },
                )
            }

            // Real TikTok Floating Top Bar: Sound toggle | Following • Friends • For You | Search
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sound_toggle_pill"),
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle sound",
                            tint = if (soundEnabled) PakCyan else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Centered TikTok Feed Tabs: Following | Friends | For You
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FeedTab.entries.forEach { tab ->
                            val isSelected = tab == selectedFeedTab
                            val tabTag = when (tab) {
                                FeedTab.FOLLOWING -> "feed_tab_following"
                                FeedTab.FRIENDS -> "feed_tab_friends"
                                FeedTab.FOR_YOU -> "feed_tab_for_you"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectFeedTab(tab) }
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                    .testTag(tabTag),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.62f),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 24.dp else 0.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isSelected) Color.White else Color.Transparent)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = Color.White,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = posts.isNotEmpty() && !soundEnabled,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        color = PakCrimson,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onEnableSound)
                            .testTag("sound_banner_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sound_banner_prompt),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedEmptyState(
    selectedTab: FeedTab,
    onUpload: () -> Unit,
    onGoLive: () -> Unit,
    onOpenSounds: () -> Unit,
    onSwitchToForYou: () -> Unit,
) {
    val (headline, subtitle) = when (selectedTab) {
        FeedTab.FOR_YOU -> "Pehli Video Upload Karein" to
            "Abhi feed khali hai. Apni pehli video post karein (+20 Coins bonus) ya LIVE aayein!"
        FeedTab.FOLLOWING -> "Following Feed Khali Hai" to
            "Jab aap creators ko follow karenge ya naye videos aayenge to wo yahan dikhenge."
        FeedTab.FRIENDS -> "Friends Feed" to
            "Doston ke sath connect karein ya apni nayi video upload karke share karein."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = PakCyan,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onUpload,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PakCrimson,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_upload_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload Video (+20 Coins)", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onGoLive,
                        border = BorderStroke(1.dp, PakCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_go_live_button"),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = PakCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go LIVE", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = if (selectedTab == FeedTab.FOR_YOU) onOpenSounds else onSwitchToForYou,
                        border = BorderStroke(1.dp, PakCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_secondary_button"),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PakCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedTab == FeedTab.FOR_YOU) "Sounds" else "For You",
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PakTokBottomBar(
    selectedTab: FeedTab,
    unreadNotificationsCount: Int,
    onHome: () -> Unit,
    onFriends: () -> Unit,
    onUpload: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    Surface(
        color = Color.Black,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFF22222B))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomNavItem(
                    icon = Icons.Rounded.Home,
                    label = stringResource(R.string.nav_home),
                    selected = selectedTab != FeedTab.FRIENDS,
                    badgeCount = 0,
                    testTag = "bottom_home",
                    onClick = onHome,
                )
                BottomNavItem(
                    icon = Icons.Rounded.Group,
                    label = stringResource(R.string.nav_friends),
                    selected = selectedTab == FeedTab.FRIENDS,
                    badgeCount = 0,
                    testTag = "bottom_friends",
                    onClick = onFriends,
                )

                // Authentic TikTok layered cyan / crimson / white '+' create button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onUpload)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("bottom_upload_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 32.dp)
                                .align(Alignment.CenterStart)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PakCyan)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 32.dp)
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PakCrimson)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 40.dp, height = 32.dp)
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_upload),
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                BottomNavItem(
                    icon = Icons.Rounded.Notifications,
                    label = stringResource(R.string.nav_notifications),
                    selected = false,
                    badgeCount = unreadNotificationsCount,
                    testTag = "bottom_notifications",
                    onClick = onNotifications,
                )
                BottomNavItem(
                    icon = Icons.Rounded.Person,
                    label = stringResource(R.string.nav_profile),
                    selected = false,
                    badgeCount = 0,
                    testTag = "bottom_profile",
                    onClick = onProfile,
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
) {
    val contentTint = if (selected) Color.White else Color.White.copy(alpha = 0.65f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag),
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(22.dp),
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-4).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(PakCrimson),
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = contentTint,
            maxLines = 1,
        )
    }
}
