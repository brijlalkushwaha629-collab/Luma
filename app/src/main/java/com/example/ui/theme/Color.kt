package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Luma Prism Brand Palette
val PrismPurple = Color(0xFF8B5CF6)
val PrismPink = Color(0xFFEC4899)
val PrismOrange = Color(0xFFF97316)
val PrismBlue = Color(0xFF3B82F6)
val PrismCyan = Color(0xFF06B6D4)

val PrismGradientBrush = Brush.linearGradient(
    colors = listOf(PrismPurple, PrismPink, PrismOrange)
)

val StoryRingBrush = Brush.sweepGradient(
    colors = listOf(PrismOrange, PrismPink, PrismPurple, PrismBlue, PrismCyan, PrismOrange)
)

val ActionGradientBrush = Brush.horizontalGradient(
    colors = listOf(PrismBlue, PrismPurple, PrismPink, PrismOrange)
)

val LikeRed = Color(0xFFFF3366)
val VerifiedBlue = Color(0xFF38BDF8)
val OnlineGreen = Color(0xFF22C55E)
val DangerRed = Color(0xFFEF4444)

// Dark Theme Tokens (Cosmic Obsidian)
val DarkBackground = Color(0xFF08080F)
val DarkSurface = Color(0xFF10101B)
val DarkSurfaceVariant = Color(0xFF19192A)
val DarkSurfaceContainerHigh = Color(0xFF222238)
val DarkOnBackground = Color(0xFFF7F7FC)
val DarkOnSurface = Color(0xFFF2F2FA)
val DarkOnSurfaceVariant = Color(0xFF9E9FB8)
val DarkOutline = Color(0xFF2A2A42)
val DarkPrimary = Color(0xFFA78BFA)
val DarkSecondary = Color(0xFFF472B6)
val DarkTertiary = Color(0xFFFB923C)

// Light Theme Tokens (Gallery Daylight)
val LightBackground = Color(0xFFFAFAFE)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F0F8)
val LightSurfaceContainerHigh = Color(0xFFE7E5F4)
val LightOnBackground = Color(0xFF0F0E1B)
val LightOnSurface = Color(0xFF131222)
val LightOnSurfaceVariant = Color(0xFF64637E)
val LightOutline = Color(0xFFDFDCEB)
val LightPrimary = Color(0xFF7C3AED)
val LightSecondary = Color(0xFFDB2777)
val LightTertiary = Color(0xFFEA580C)
