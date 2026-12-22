package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.MediaUtils
import com.example.ui.components.LumaMediaImage
import com.example.ui.components.PrismButton
import com.example.viewmodel.LumaViewModel

@Composable
fun CreateScreen(
    initialMode: String = "POST", // POST | REEL | STORY
    viewModel: LumaViewModel,
    onPublished: (mode: String) -> Unit
) {
    val context = LocalContext.current

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    val selectedMedia = remember { mutableStateListOf<String>() }
    var selectedVideoUri by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("IMAGE") }
    var selectedFilter by remember { mutableStateOf("Original") }
    var selectedRatio by remember(mode) { mutableStateOf(if (mode == "REEL" || mode == "STORY") "9:16" else "4:5") }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var highlightTitle by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var isPublishing by remember { mutableStateOf(false) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedMedia.clear()
            selectedVideoUri = ""
            mediaType = "IMAGE"
            uris.take(4).forEach { uri ->
                MediaUtils.compressUriToDataUri(context, uri, cropRatio = selectedRatio)
                    ?.let { selectedMedia.add(it) }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMedia.clear()
            selectedVideoUri = uri.toString()
            mediaType = "VIDEO"
            val thumb = MediaUtils.extractVideoThumbnailDataUri(context, uri)
                ?: "asset:img_feed_neon_city"
            selectedMedia.add(thumb)
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            selectedVideoUri = ""
            mediaType = "IMAGE"
            val dataUri = MediaUtils.bitmapToDataUri(bitmap, maxDimension = 640, quality = 62)
            if (selectedMedia.size >= 4) selectedMedia.removeAt(0)
            selectedMedia.add(dataUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraPreviewLauncher.launch(null)
        else viewModel.showToast("Camera permission needed to capture photos.")
    }

    val presetAssets = listOf(
        "asset:img_feed_neon_city" to "Tokyo",
        "asset:img_feed_coastal_sunset" to "Amalfi",
        "asset:img_feed_studio_art" to "Studio"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = when (mode) {
                "REEL" -> "Create Reel"
                "STORY" -> "Share 24h Story"
                else -> "New Post"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Mode selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("POST" to "Post", "REEL" to "Reel (9:16)", "STORY" to "Story (24h)").forEach { (key, label) ->
                FilterChip(
                    selected = mode == key,
                    onClick = {
                        mode = key
                        selectedRatio = if (key == "POST") "4:5" else "9:16"
                    },
                    label = { Text(label) }
                )
            }
        }

        // Media preview box
        val previewAspect = when (selectedRatio) {
            "1:1" -> 1f
            "16:9" -> 16f / 9f
            "9:16" -> 0.72f
            else -> 0.9f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(previewAspect)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (selectedMedia.isNotEmpty()) {
                LumaMediaImage(
                    mediaData = selectedMedia.first(),
                    contentDescription = "Selected preview",
                    filterName = selectedFilter,
                    modifier = Modifier.fillMaxSize()
                )
                if (selectedMedia.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xAA000000),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "${selectedMedia.size} photos",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Pick photos, video, or capture with camera",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Zero-permission Photo Picker + Video Picker + Camera buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("pick_photo_button"),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Photos", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("pick_video_button"),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.VideoCall, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Video", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) cameraPreviewLauncher.launch(null)
                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("capture_camera_button"),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Camera", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Quick studio backdrop selector (bundled artwork)
        Text("Or choose Luma studio artwork", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presetAssets.forEach { (asset, label) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = if (selectedMedia.contains(asset)) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .width(84.dp)
                        .height(56.dp)
                        .clickable {
                            selectedVideoUri = ""
                            mediaType = "IMAGE"
                            if (selectedMedia.contains(asset)) selectedMedia.remove(asset)
                            else {
                                if (mode != "POST") selectedMedia.clear()
                                if (selectedMedia.size < 4) selectedMedia.add(asset)
                            }
                        }
                ) {
                    Box {
                        LumaMediaImage(asset, label, modifier = Modifier.fillMaxSize())
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .background(Color(0x88000000))
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Image filters & crop ratio selector
        if (mode != "STORY") {
            Text("Filters", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MediaUtils.FILTERS) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }

            Text("Crop Ratio", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaUtils.ASPECT_RATIOS.forEach { ratio ->
                    FilterChip(
                        selected = selectedRatio == ratio,
                        onClick = { selectedRatio = ratio },
                        label = { Text(ratio) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(if (mode == "STORY") 160 else 500) },
            label = { Text("Caption & #hashtags") },
            placeholder = { Text("Write a caption... add #hashtags") },
            minLines = 3,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
        )

        if (mode == "STORY") {
            OutlinedTextField(
                value = highlightTitle,
                onValueChange = { highlightTitle = it.take(30) },
                label = { Text("Save to Highlight (optional)") },
                placeholder = { Text("e.g. Travel, Vibes, Art") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it.take(80) },
                label = { Text("Location (optional)") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = tagsInput,
                onValueChange = { tagsInput = it.take(150) },
                label = { Text("Tag users (comma separated)") },
                placeholder = { Text("@alex, @maya") },
                leadingIcon = { Icon(Icons.Rounded.PersonAdd, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC", "PRIVATE").forEach { option ->
                    FilterChip(
                        selected = visibility == option,
                        onClick = { visibility = option },
                        label = { Text(if (option == "PUBLIC") "Public" else "Private") }
                    )
                }
            }
        }

        PrismButton(
            text = when (mode) {
                "REEL" -> "Publish Reel"
                "STORY" -> "Post 24h Story"
                else -> "Share Post"
            },
            enabled = selectedMedia.isNotEmpty(),
            loading = isPublishing,
            onClick = {
                isPublishing = true
                if (mode == "STORY") {
                    viewModel.createStory(
                        mediaType = mediaType,
                        mediaData = selectedMedia.first(),
                        videoUri = selectedVideoUri,
                        caption = caption,
                        highlightTitle = highlightTitle
                    ) { ok ->
                        isPublishing = false
                        if (ok) onPublished(mode)
                    }
                } else {
                    val tagged = tagsInput.split(",").map { it.trim().removePrefix("@") }.filter { it.isNotBlank() }
                    viewModel.createPostOrReel(
                        mediaKind = mode,
                        mediaType = mediaType,
                        mediaItems = selectedMedia.toList(),
                        videoUri = selectedVideoUri,
                        filterName = selectedFilter,
                        aspectRatio = selectedRatio,
                        caption = caption,
                        location = location,
                        taggedUsers = tagged,
                        visibility = visibility
                    ) { ok ->
                        isPublishing = false
                        if (ok) onPublished(mode)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publish_content_button")
        )

        Spacer(Modifier.height(24.dp))
    }
}
