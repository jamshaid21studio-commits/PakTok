package com.example.ui.feed

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FeedPost
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PakBlueTick
import com.example.ui.theme.PakCrimson
import com.example.ui.theme.PakCyan
import com.example.ui.theme.PakGold
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerCard(
    post: FeedPost,
    isActive: Boolean,
    soundEnabled: Boolean,
    exoPlayer: ExoPlayer,
    onEnableSound: () -> Unit,
    onLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onComment: () -> Unit,
    onGift: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onFollow: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showBigHeart by remember { mutableStateOf(false) }
    var isUserPaused by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }

    val heartScale by animateFloatAsState(
        targetValue = if (showBigHeart) 1.25f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "doubleTapHeart",
    )

    LaunchedEffect(showBigHeart) {
        if (showBigHeart) {
            delay(650)
            showBigHeart = false
        }
    }

    LaunchedEffect(isActive) {
        if (!isActive) {
            isUserPaused = false
        }
    }

    if (isActive) {
        DisposableEffect(exoPlayer) {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                }
            }
            exoPlayer.addListener(listener)
            onDispose { exoPlayer.removeListener(listener) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(isActive, soundEnabled) {
                detectTapGestures(
                    onTap = {
                        if (!soundEnabled) {
                            onEnableSound()
                        } else if (isActive) {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                isUserPaused = true
                            } else {
                                exoPlayer.play()
                                isUserPaused = false
                            }
                        }
                    },
                    onDoubleTap = {
                        showBigHeart = true
                        onDoubleTapLike()
                    },
                )
            }
    ) {
        if (isActive) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_paktok_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top & bottom contrast gradients so overlays always remain legible
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Center pause indicator
        AnimatedVisibility(
            visible = isActive && isUserPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
        }

        // Center double-tap heart burst
        if (heartScale > 0.02f) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = PakCrimson,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(110.dp)
                    .scale(heartScale),
            )
        }

        // Right-hand vertical action rail
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 18.dp),
        ) {
            CreatorAvatarButton(
                avatarUrl = post.avatarUrl,
                onClick = onOpenProfile,
            )

            ActionRailButton(
                icon = Icons.Rounded.Favorite,
                label = formatCount(post.likesCount),
                containerColor = if (post.likedByMe) PakCrimson else Color.Black.copy(alpha = 0.50f),
                contentColor = Color.White,
                contentDescription = stringResource(R.string.cd_like),
                testTag = "like_button_${post.id}",
                onClick = onLike,
            )

            ActionRailButton(
                icon = Icons.Rounded.ChatBubble,
                label = formatCount(post.commentsCount),
                containerColor = Color.Black.copy(alpha = 0.50f),
                contentColor = Color.White,
                contentDescription = stringResource(R.string.cd_comment),
                testTag = "comment_button_${post.id}",
                onClick = onComment,
            )

            ActionRailButton(
                icon = Icons.Rounded.CardGiftcard,
                label = "Gift",
                containerColor = PakGold,
                contentColor = Color.Black,
                contentDescription = stringResource(R.string.cd_gift),
                testTag = "gift_button_${post.id}",
                onClick = onGift,
            )

            ActionRailButton(
                icon = Icons.AutoMirrored.Rounded.Reply,
                label = "Share",
                containerColor = Color.Black.copy(alpha = 0.50f),
                contentColor = Color.White,
                contentDescription = stringResource(R.string.cd_share),
                testTag = "share_button_${post.id}",
                onClick = onShare,
            )

            ActionRailButton(
                icon = Icons.Rounded.Download,
                label = "Save",
                containerColor = PakCyan,
                contentColor = Color.Black,
                contentDescription = stringResource(R.string.cd_save),
                testTag = "save_button_${post.id}",
                onClick = onSave,
            )
        }

        // Bottom-left creator metadata, hashtags & sound strip
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 78.dp, bottom = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CreatorAvatarSmall(
                    avatarUrl = post.avatarUrl,
                    onClick = onOpenProfile,
                )
                Text(
                    text = post.creatorHandle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onOpenProfile),
                )
                if (post.creatorVerified) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = stringResource(R.string.cd_verified_badge),
                        tint = PakBlueTick,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (!post.isUserUploaded) {
                    Surface(
                        color = if (post.followingCreator) ObsidianElevated else PakCrimson,
                        shape = RoundedCornerShape(8.dp),
                        border = if (post.followingCreator) BorderStroke(1.dp, PakCyan.copy(alpha = 0.5f)) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onFollow)
                            .testTag("follow_button_${post.id}"),
                    ) {
                        Text(
                            text = if (post.followingCreator) "Following" else "Follow",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (post.followingCreator) PakCyan else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = post.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (post.hashtags.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = post.hashtags,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = PakCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = post.soundLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = null,
                    tint = if (soundEnabled) PakCyan else PakCrimson,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (soundEnabled) stringResource(R.string.sound_status_on) else stringResource(R.string.sound_status_muted),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (soundEnabled) PakCyan else PakCrimson,
                )
                if (isBuffering) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorAvatarButton(
    avatarUrl: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick)
            .testTag("rail_profile_button"),
    ) {
        if (avatarUrl.isBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_creator_avatar),
                contentDescription = stringResource(R.string.cd_profile_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = avatarUrl,
                placeholder = painterResource(id = R.drawable.img_creator_avatar),
                error = painterResource(id = R.drawable.img_creator_avatar),
                contentDescription = stringResource(R.string.cd_profile_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CreatorAvatarSmall(
    avatarUrl: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
    ) {
        if (avatarUrl.isBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_creator_avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = avatarUrl,
                placeholder = painterResource(id = R.drawable.img_creator_avatar),
                error = painterResource(id = R.drawable.img_creator_avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ActionRailButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(containerColor)
                .testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(23.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}

private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000f)
        count >= 1_000L -> String.format("%.1fK", count / 1_000f)
        else -> count.toString()
    }
}
