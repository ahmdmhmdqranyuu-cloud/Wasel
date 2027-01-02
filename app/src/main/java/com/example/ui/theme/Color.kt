package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.aistudio.wasel.core.ui.theme.WaselBrandColors

// Unified Wasel Orange Brand Palette matching reference UI mockups
val WaselCoral = WaselBrandColors.BrandOrange
val WaselCoralBright = WaselBrandColors.BrandOrangeBright
val WaselCoralDark = WaselBrandColors.BrandOrangeDeep
val WaselCoralSoft = WaselBrandColors.BrandPeach

val WaselEmerald = WaselBrandColors.Success
val WaselEmeraldSoft = WaselBrandColors.SuccessContainer

val WaselTeal = WaselBrandColors.Teal
val WaselTealSoft = WaselBrandColors.TealContainer

val WaselAmber = Color(0xFFF59E0B)
val WaselAmberSoft = Color(0xFFFEF3C7)

val WaselCrimson = WaselBrandColors.Danger
val WaselCrimsonSoft = Color(0xFFFEE2E2)

val WarmBackground = WaselBrandColors.Background
val WarmSurface = WaselBrandColors.Surface
val WarmSurfaceVariant = WaselBrandColors.SurfaceVariant
val WarmOutline = WaselBrandColors.Border

val EspressoInk = WaselBrandColors.Ink
val EspressoMuted = WaselBrandColors.Muted

val DarkBackground = WaselBrandColors.Background
val DarkSurface = WaselBrandColors.Surface
val DarkSurfaceVariant = WaselBrandColors.SurfaceVariant
val DarkOutline = WaselBrandColors.Border
val DarkInk = WaselBrandColors.Ink
val DarkMuted = WaselBrandColors.Muted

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
