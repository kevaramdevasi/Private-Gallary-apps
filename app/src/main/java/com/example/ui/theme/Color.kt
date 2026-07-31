package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Frosted Glass Theme Colors
val PrimaryBlue = Color(0xFF6366F1) // Indigo 500
val PrimaryBlueDark = Color(0xFF4F46E5)
val AccentPurple = Color(0xFFA855F7) // Purple 500
val AccentCyan = Color(0xFF06B6D4)
val AccentPink = Color(0xFFEC4899)
val AccentAmber = Color(0xFFF59E0B)

// Frosted Dark Theme Colors
val DarkBackground = Color(0xFF0A0C10)
val DarkSurface = Color(0xFF141824)
val DarkSurfaceVariant = Color(0xFF1E2436)
val DarkSurfaceCard = Color(0x1AFFFFFF) // 10% white for frosted glass effect
val DarkSurfaceGlassHeader = Color(0x260A0C10)
val DarkBorderGlass = Color(0x26FFFFFF) // 15% white border
val DarkBorderGlassSubtle = Color(0x14FFFFFF) // 8% white border

val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextMuted = Color(0xFF64748B)

// Frosted Light Theme Colors
val LightBackground = Color(0xFFF1F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightSurfaceCard = Color(0xCCFFFFFF)
val LightBorderGlass = Color(0x33000000)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Status Colors
val ErrorRed = Color(0xFFEF4444)
val SuccessGreen = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)

// Frosted Glass Gradients
val FrostedPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF6366F1), Color(0xFFA855F7))
)

val FrostedGlassBackgroundGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF0A0C10), Color(0xFF121624), Color(0xFF0A0C10))
)


