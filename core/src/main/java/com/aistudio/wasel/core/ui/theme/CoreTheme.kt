package com.aistudio.wasel.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object WaselBrandColors {
    val CustomerPrimary = Color(0xFFE1481F)
    val CustomerContainer = Color(0xFFFFEDE6)
    val MerchantPrimary = Color(0xFF1D4ED8)
    val MerchantContainer = Color(0xFFE8EFFF)
    val DriverPrimary = Color(0xFF0F8A6E)
    val DriverContainer = Color(0xFFE3F5F0)
    val AdminPrimary = Color(0xFF4338CA)
    val AdminContainer = Color(0xFFEEF2FF)
    val Background = Color(0xFFF7F8FA)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF181C23)
    val Muted = Color(0xFF667085)
    val Border = Color(0xFFE5E7EB)
    val Success = Color(0xFF15803D)
    val Warning = Color(0xFFB45309)
    val Danger = Color(0xFFDC2626)
}

private val WaselTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
)

private val WaselShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun WaselCoreTheme(
    primaryColor: Color,
    primaryContainerColor: Color,
    rtl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = lightColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = primaryContainerColor,
        onPrimaryContainer = primaryColor,
        secondary = WaselBrandColors.Ink,
        onSecondary = Color.White,
        background = WaselBrandColors.Background,
        onBackground = WaselBrandColors.Ink,
        surface = WaselBrandColors.Surface,
        onSurface = WaselBrandColors.Ink,
        surfaceVariant = Color(0xFFF0F2F5),
        onSurfaceVariant = WaselBrandColors.Muted,
        outline = WaselBrandColors.Border,
        error = WaselBrandColors.Danger,
        onError = Color.White,
    )
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WaselTypography,
            shapes = WaselShapes,
            content = content,
        )
    }
}
