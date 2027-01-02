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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.R

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold),
)

object WaselBrandColors {
    // Unified orange brand system matching the uploaded Wassally / Merchant / Driver mockups
    val BrandOrange = Color(0xFFF25C05)
    val BrandOrangeBright = Color(0xFFFF7A1A)
    val BrandOrangeDeep = Color(0xFFD94600)
    val BrandPeach = Color(0xFFF6E2C8)
    val BrandPeachStrong = Color(0xFFECD0AE)

    val CustomerPrimary = BrandOrange
    val CustomerContainer = BrandPeach
    val MerchantPrimary = BrandOrange
    val MerchantContainer = BrandPeach
    val DriverPrimary = BrandOrange
    val DriverContainer = BrandPeach
    val AdminPrimary = Color(0xFF4338CA)
    val AdminContainer = Color(0xFFE6DEC8)

    // Unified Warm Beige Palette (replaces all white & dark/black backgrounds)
    val Background = Color(0xFFF2E5CF)
    val Surface = Color(0xFFFBF3E4)
    val SurfaceHighlight = Color(0xFFFFF8EB)
    val SurfaceVariant = Color(0xFFEADAC0)
    val Ink = Color(0xFF2B1D14)
    val Muted = Color(0xFF6D5849)
    val Border = Color(0xFFD8C2A2)
    val DarkBackground = Color(0xFFF2E5CF)
    val DarkSurface = Color(0xFFFBF3E4)
    val DarkSurfaceVariant = Color(0xFFEADAC0)
    val DarkInk = Color(0xFF2B1D14)
    val DarkMuted = Color(0xFF6D5849)
    val DarkBorder = Color(0xFFD8C2A2)
    val Success = Color(0xFF16A34A)
    val SuccessContainer = Color(0xFFE2EFE0)
    val Teal = Color(0xFF0F9D8A)
    val TealContainer = Color(0xFFDDEEE5)
    val VerifiedBlue = Color(0xFF1D9BF0)
    val Warning = Color(0xFFB45309)
    val WarningContainer = Color(0xFFF5E3C3)
    val Danger = Color(0xFFDC2626)
}

private val WaselTypography = Typography(
    displaySmall = TextStyle(fontFamily = CairoFontFamily, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = CairoFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = CairoFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = CairoFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = CairoFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = CairoFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = CairoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = CairoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = CairoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp),
)

private val WaselShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun WaselCoreTheme(
    primaryColor: Color = WaselBrandColors.BrandOrange,
    primaryContainerColor: Color = WaselBrandColors.BrandPeach,
    rtl: Boolean = true,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Always use the warm beige 3D color scheme across all 3 apps (never white or black).
    val scheme = lightColorScheme(
        primary = primaryColor,
        onPrimary = Color(0xFFFFF8EE),
        primaryContainer = primaryContainerColor,
        onPrimaryContainer = primaryColor,
        secondary = WaselBrandColors.Ink,
        onSecondary = Color(0xFFFFF8EE),
        background = WaselBrandColors.Background,
        onBackground = WaselBrandColors.Ink,
        surface = WaselBrandColors.Surface,
        onSurface = WaselBrandColors.Ink,
        surfaceVariant = WaselBrandColors.SurfaceVariant,
        onSurfaceVariant = WaselBrandColors.Muted,
        outline = WaselBrandColors.Border,
        outlineVariant = WaselBrandColors.Border.copy(alpha = 0.7f),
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

