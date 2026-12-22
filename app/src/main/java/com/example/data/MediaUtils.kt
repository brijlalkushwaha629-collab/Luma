package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.R
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

object MediaUtils {
    val FILTERS = listOf("Original", "Aurora", "Sunset", "Noir", "Prism", "Warm")
    val ASPECT_RATIOS = listOf("4:5", "1:1", "16:9", "9:16")

    fun resolveDrawableRes(mediaData: String): Int? {
        return when (mediaData) {
            "asset:img_feed_neon_city" -> R.drawable.img_feed_neon_city
            "asset:img_feed_coastal_sunset" -> R.drawable.img_feed_coastal_sunset
            "asset:img_feed_studio_art" -> R.drawable.img_feed_studio_art
            "asset:img_auth_hero" -> R.drawable.img_auth_hero
            "asset:ic_luma_logo" -> R.drawable.ic_luma_logo
            else -> null
        }
    }

    fun decodeBase64DataUri(dataUri: String): Bitmap? {
        return try {
            val base64Part = when {
                dataUri.startsWith("data:image") -> dataUri.substringAfter("base64,", "")
                else -> ""
            }
            if (base64Part.isBlank()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun compressUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 640,
        quality: Int = 60,
        cropRatio: String = "Original"
    ): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val cropped = applyCropRatio(original, cropRatio)
            bitmapToDataUri(cropped, maxDimension, quality)
        } catch (_: Exception) {
            null
        }
    }

    fun extractVideoThumbnailDataUri(context: Context, videoUri: Uri): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, videoUri)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return "asset:img_feed_neon_city"
            bitmapToDataUri(frame, maxDimension = 540, quality = 58)
        } catch (_: Exception) {
            "asset:img_feed_neon_city"
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun bitmapToDataUri(bitmap: Bitmap, maxDimension: Int = 640, quality: Int = 60): String {
        val scale = min(1f, maxDimension.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1))
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val resized = if (targetW != bitmap.width || targetH != bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else bitmap

        var currentQuality = quality
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
            bytes = out.toByteArray()
            currentQuality -= 10
        } while (bytes.size > 165_000 && currentQuality >= 25)

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    private fun applyCropRatio(bitmap: Bitmap, cropRatio: String): Bitmap {
        val targetAspect = when (cropRatio) {
            "1:1" -> 1f
            "4:5" -> 4f / 5f
            "16:9" -> 16f / 9f
            "9:16" -> 9f / 16f
            else -> return bitmap
        }
        val currentAspect = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
        return if (currentAspect > targetAspect) {
            val newW = (bitmap.height * targetAspect).toInt().coerceIn(1, bitmap.width)
            val startX = (bitmap.width - newW) / 2
            Bitmap.createBitmap(bitmap, startX, 0, newW, bitmap.height)
        } else {
            val newH = (bitmap.width / targetAspect).toInt().coerceIn(1, bitmap.height)
            val startY = (bitmap.height - newH) / 2
            Bitmap.createBitmap(bitmap, 0, startY, bitmap.width, newH)
        }
    }

    fun colorFilterFor(filterName: String): ColorFilter? {
        return when (filterName) {
            "Noir" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            "Aurora" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.05f, 0f, 0.12f, 0f, -6f,
                        0f, 0.96f, 0.15f, 0f, 0f,
                        0.12f, 0.08f, 1.25f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "Sunset" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.22f, 0.06f, 0f, 0f, 14f,
                        0f, 0.98f, 0f, 0f, 4f,
                        0f, 0f, 0.85f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "Prism" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.2f, 0f, 0.1f, 0f, 6f,
                        0.05f, 1.15f, 0.05f, 0f, 4f,
                        0.1f, 0f, 1.22f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "Warm" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.15f, 0f, 0f, 0f, 12f,
                        0f, 1.05f, 0f, 0f, 6f,
                        0f, 0f, 0.90f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            else -> null
        }
    }

    fun formatCompactCount(count: Long): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
            count >= 1_000 -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
            else -> count.toString()
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        val ts = timestamp ?: return "Just now"
        val diffMs = (System.currentTimeMillis() - ts.toDate().time).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val days = TimeUnit.MILLISECONDS.toDays(diffMs)
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m"
            hours < 24 -> "${hours}h"
            days < 7 -> "${days}d"
            else -> "${days / 7}w"
        }
    }

    fun extractHashtags(caption: String): List<String> {
        return Regex("#([a-zA-Z0-9_]+)")
            .findAll(caption)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .take(15)
            .toList()
    }

    fun deterministicConversationId(uidA: String, uidB: String): String {
        val pair = listOf(uidA, uidB).sorted()
        return "${pair[0]}_${pair[1]}"
    }
}
