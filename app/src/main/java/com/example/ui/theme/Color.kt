package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default Wasel Brand Palette (overridden dynamically from Admin app_config/main)
val WaselCoral = Color(0xFFE1481F)
val WaselCoralDark = Color(0xFFB93613)
val WaselCoralSoft = Color(0xFFFFEFEA)

val WaselEmerald = Color(0xFF0F8A6E)
val WaselEmeraldSoft = Color(0xFFE6F6F2)

val WaselAmber = Color(0xFFF59E0B)
val WaselAmberSoft = Color(0xFFFEF3C7)

val WaselCrimson = Color(0xFFDC2626)
val WaselCrimsonSoft = Color(0xFFFEE2E2)

val WarmBackground = Color(0xFFFAF8F6)
val WarmSurface = Color(0xFFFFFFFF)
val WarmSurfaceVariant = Color(0xFFF3EFEA)
val WarmOutline = Color(0xFFE6DFD8)

val EspressoInk = Color(0xFF1E1A18)
val EspressoMuted = Color(0xFF6B625C)

val DarkBackground = Color(0xFF141110)
val DarkSurface = Color(0xFF1E1A18)
val DarkSurfaceVariant = Color(0xFF2B2522)
val DarkOutline = Color(0xFF3E3631)
val DarkInk = Color(0xFFF8F4F0)
val DarkMuted = Color(0xFFB7ACA4)

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val colorLong = when (cleaned.length) {
            6 -> ("FF$cleaned").toLong(16)
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(colorLong)
    } catch (_: Exception) {
        fallback
    }
}
