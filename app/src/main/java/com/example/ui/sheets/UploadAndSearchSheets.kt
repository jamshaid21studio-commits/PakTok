package com.example.ui.sheets

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.FeedPost
import com.example.data.model.StarterData
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PakCrimson
import com.example.ui.theme.PakCyan
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun UploadVideoSheet(
    selectedSound: String,
    onSelectSound: (String) -> Unit,
    onOpenSoundsLibrary: () -> Unit,
    onDismiss: () -> Unit,
    onUpload: (title: String, hashtags: String, soundLabel: String, localVideoUri: String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var isCopying by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf("") }
    var soundDropdownExpanded by remember { mutableStateOf(false) }

    val soundOptions = remember {
        listOf("Original Awaz (Apni)") + StarterData.soundLibrary.map { "${it.name} - ${it.artist}" }
    }

    val previewPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(previewPlayer) {
        onDispose { previewPlayer.release() }
    }

    LaunchedEffect(pickedVideoUri) {
        val uri = pickedVideoUri
        if (uri != null) {
            previewPlayer.setMediaItem(MediaItem.fromUri(uri))
            previewPlayer.prepare()
            previewPlayer.playWhenReady = true
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCopying = true
            scope.launch {
                val persisted = copyVideoToAppStorage(context, uri)
                isCopying = false
                if (persisted != null) {
                    pickedVideoUri = persisted
                } else {
                    onNotify("Video load nahi ho saki, dobara try karo")
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Video Upload Karo",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )

            Button(
                onClick = {
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PakCrimson,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pick_video_button"),
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isCopying -> "Video tayar ho rahi hai..."
                        pickedVideoUri != null -> "Video Selected (Change Karo)"
                        else -> "Gallery Se Video Select Karo"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }

            if (pickedVideoUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                player = previewPlayer
                            }
                        },
                        onRelease = { view -> view.player = null },
                        modifier = Modifier.fillMaxWidth().height(190.dp),
                    )
                }
            }

            PakTokInputField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = "Title likho...",
                testTag = "upload_title_input",
            )
            PakTokInputField(
                value = hashtags,
                onValueChange = { if (it.length <= 120) hashtags = it },
                label = "#Hashtag (Ex: #viral #car #fyp)",
                testTag = "upload_tags_input",
            )

            Text(
                text = "Sound Select Karo - ALL Sounds",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
            )

            Box {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { soundDropdownExpanded = true },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PakCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedSound,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = PakCyan)
                    }
                }
                DropdownMenu(
                    expanded = soundDropdownExpanded,
                    onDismissRequest = { soundDropdownExpanded = false },
                    modifier = Modifier.heightIn(max = 300.dp),
                ) {
                    soundOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                onSelectSound(option)
                                soundDropdownExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenSoundsLibrary,
                border = BorderStroke(1.dp, PakCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PakCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Sounds Library Kholo - Sab Dekho", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val uri = pickedVideoUri
                    if (uri == null) {
                        onNotify("Pehle gallery se video select karo!")
                    } else {
                        onUpload(
                            title.ifBlank { "Meri Nayi Video" },
                            hashtags.ifBlank { "#viral #fyp" },
                            selectedSound,
                            uri,
                        )
                    }
                },
                enabled = !isCopying,
                colors = ButtonDefaults.buttonColors(containerColor = PakCrimson, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("post_video_button"),
            ) {
                Text("POST KARO (+20 Coins)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private suspend fun copyVideoToAppStorage(context: Context, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "paktok_videos").apply { mkdirs() }
            val destFile = File(dir, "vid_${UUID.randomUUID()}.mp4")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchVideosSheet(
    posts: List<FeedPost>,
    onDismiss: () -> Unit,
    onJumpToPost: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val matches = remember(query, posts) {
        val q = query.trim()
        posts.mapIndexedNotNull { idx, post ->
            if (q.isEmpty() ||
                post.title.contains(q, ignoreCase = true) ||
                post.hashtags.contains(q, ignoreCase = true) ||
                post.creatorHandle.contains(q, ignoreCase = true) ||
                post.soundLabel.contains(q, ignoreCase = true)
            ) {
                idx to post
            } else null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Video Search Karo",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Title, #Hashtag ya @username likho...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PakCyan) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedBorderColor = PakCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_videos_input"),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (matches.isEmpty()) {
                    item {
                        Text(
                            text = "Ye wali video nahi mili",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                } else {
                    itemsIndexed(matches, key = { _, pair -> pair.second.id }) { _, (index, post) ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToPost(index) },
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "${post.creatorHandle} • ${post.hashtags}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PakCyan,
                                )
                                Text(
                                    text = "Sound: ${post.soundLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
