package com.example.ui.components

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.MediaUtils
import com.example.ui.theme.ActionGradientBrush
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismGradientBrush
import com.example.ui.theme.PrismOrange
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismPurple
import com.example.ui.theme.StoryRingBrush
import com.example.ui.theme.VerifiedBlue

@Composable
fun LumaWordmark(
    modifier: Modifier = Modifier,
    fontSize: Int = 28
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size((fontSize + 4).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PrismGradientBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Luma logo",
                tint = Color.White,
                modifier = Modifier.size((fontSize - 8).dp)
            )
        }
        Text(
            text = "luma",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp,
            letterSpacing = (-1).sp,
            style = MaterialTheme.typography.displayMedium.copy(
                brush = PrismGradientBrush
            )
        )
    }
}

@Composable
fun LumaMediaImage(
    mediaData: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    filterName: String = "Original",
    contentScale: ContentScale = ContentScale.Crop
) {
    val colorFilter = remember(filterName) { MediaUtils.colorFilterFor(filterName) }
    val drawableRes = remember(mediaData) { MediaUtils.resolveDrawableRes(mediaData) }

    when {
        drawableRes != null -> {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
        mediaData.startsWith("data:image") -> {
            val bitmap = remember(mediaData) { MediaUtils.decodeBase64DataUri(mediaData) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    colorFilter = colorFilter,
                    modifier = modifier
                )
            } else {
                FallbackGradientBox(modifier)
            }
        }
        mediaData.startsWith("http") || mediaData.startsWith("content://") -> {
            AsyncImage(
                model = mediaData,
                contentDescription = contentDescription,
                contentScale = contentScale,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
        else -> {
            FallbackGradientBox(modifier)
        }
    }
}

@Composable
private fun FallbackGradientBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(PrismPurple.copy(alpha = 0.4f), PrismPink.copy(alpha = 0.3f), PrismBlue.copy(alpha = 0.4f))
            )
        )
    )
}

@Composable
fun LumaAvatar(
    avatarData: String,
    username: String,
    size: Dp = 42.dp,
    hasStoryRing: Boolean = false,
    storySeen: Boolean = false,
    isOnline: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val outerSize = if (hasStoryRing) size + 8.dp else size
    val clickableModifier = if (onClick != null) {
        modifier
            .size(outerSize.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick)
    } else {
        modifier.size(outerSize)
    }

    Box(
        modifier = clickableModifier,
        contentAlignment = Alignment.Center
    ) {
        if (hasStoryRing) {
            Box(
                modifier = Modifier
                    .size(outerSize)
                    .border(
                        width = 2.5.dp,
                        brush = if (storySeen) {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.outline,
                                    MaterialTheme.colorScheme.outline
                                )
                            )
                        } else StoryRingBrush,
                        shape = CircleShape
                    )
                    .padding(3.dp)
                    .background(MaterialTheme.colorScheme.background, CircleShape)
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(PrismPurple.copy(alpha = 0.7f), PrismPink.copy(alpha = 0.7f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (avatarData.isNotBlank()) {
                LumaMediaImage(
                    mediaData = avatarData,
                    contentDescription = "$username avatar",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val initial = username.firstOrNull()?.uppercase()
                if (initial != null) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "$username avatar",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
            }
        }

        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (hasStoryRing) 4.dp else 1.dp)
                    .size(12.dp)
                    .background(MaterialTheme.colorScheme.background, CircleShape)
                    .padding(2.dp)
                    .background(OnlineGreen, CircleShape)
            )
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified creator",
        tint = VerifiedBlue,
        modifier = modifier.size(size)
    )
}

@Composable
fun PrismButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val scale by animateFloatAsState(if (enabled) 1f else 0.98f, label = "btnScale")
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        modifier = modifier
            .height(52.dp)
            .scale(scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) ActionGradientBrush
                    else Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun VideoPlayerView(
    videoUriString: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    if (isPlaying) start() else pause()
                }
                setVideoURI(Uri.parse(videoUriString))
            }
        },
        update = { view ->
            if (isPlaying && !view.isPlaying) {
                view.start()
            } else if (!isPlaying && view.isPlaying) {
                view.pause()
            }
        },
        modifier = modifier
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PrismGradientBrush.let { Brush.linearGradient(listOf(PrismPurple.copy(0.18f), PrismPink.copy(0.18f))) }),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                PrismButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.width(200.dp)
                )
            }
        }
    }
}

@Composable
fun AuroraGlowCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PrismPurple.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.1f),
                radius = size.width * 0.7f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PrismPink.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.9f, size.height * 0.22f),
                radius = size.width * 0.65f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PrismOrange.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.85f),
                radius = size.width * 0.6f
            )
        )
    }
}
