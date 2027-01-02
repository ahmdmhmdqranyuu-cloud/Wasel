package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val primary = parseHexColor(primaryHex, WaselCoral)
    val secondary = parseHexColor(secondaryHex, WaselTeal)

    val colorScheme = lightColorScheme(
        primary = primary,
        onPrimary = Color(0xFFFFF8EE),
        primaryContainer = WaselCoralSoft,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = Color(0xFFFFF8EE),
        secondaryContainer = WaselTealSoft,
        onSecondaryContainer = secondary,
        background = WarmBackground,
        onBackground = EspressoInk,
        surface = WarmSurface,
        onSurface = EspressoInk,
        surfaceVariant = WarmSurfaceVariant,
        onSurfaceVariant = EspressoMuted,
        outline = WarmOutline,
        outlineVariant = WarmOutline.copy(alpha = 0.7f),
        error = WaselCrimson,
        onError = Color.White,
        errorContainer = WaselCrimsonSoft,
        onErrorContainer = Color(0xFF991B1B),
    )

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
