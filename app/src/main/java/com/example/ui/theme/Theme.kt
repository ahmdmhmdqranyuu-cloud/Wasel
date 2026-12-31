package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val WaselShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun WaselTheme(
    primaryHex: String? = null,
    secondaryHex: String? = null,
    isRtl: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val primary = parseHexColor(primaryHex, WaselCoral)
    val secondary = parseHexColor(secondaryHex, WaselEmerald)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.2f),
            onPrimaryContainer = Color(0xFFFFD8CC),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.2f),
            onSecondaryContainer = Color(0xFFB4F0DE),
            background = DarkBackground,
            onBackground = DarkInk,
            surface = DarkSurface,
            onSurface = DarkInk,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkMuted,
            outline = DarkOutline,
            error = WaselCrimson,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.12f),
            onPrimaryContainer = Color(0xFF7D240B),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.12f),
            onSecondaryContainer = Color(0xFF065F4A),
            background = WarmBackground,
            onBackground = EspressoInk,
            surface = WarmSurface,
            onSurface = EspressoInk,
            surfaceVariant = WarmSurfaceVariant,
            onSurfaceVariant = EspressoMuted,
            outline = WarmOutline,
            error = WaselCrimson,
            onError = Color.White,
            errorContainer = WaselCrimsonSoft,
            onErrorContainer = Color(0xFF991B1B),
        )
    }

    val direction = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaselTypography,
            shapes = WaselShapes,
            content = content,
        )
    }
}
