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
    val BrandOrangeBright = Color(0xFFFF6B1A)
    val BrandOrangeDeep = Color(0xFFE04800)
    val BrandPeach = Color(0xFFFFF1E8)
    val BrandPeachStrong = Color(0xFFFFE2CE)

    val CustomerPrimary = BrandOrange
    val CustomerContainer = BrandPeach
    val MerchantPrimary = BrandOrange
    val MerchantContainer = BrandPeach
    val DriverPrimary = BrandOrange
    val DriverContainer = BrandPeach
    val AdminPrimary = Color(0xFF4338CA)
    val AdminContainer = Color(0xFFEEF2FF)

    val Background = Color(0xFFF7F7F9)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1A1D1F)
    val Muted = Color(0xFF6F767E)
    val Border = Color(0xFFEDEDED)
    val Success = Color(0xFF16A34A)
    val SuccessContainer = Color(0xFFE6F7EC)
    val Teal = Color(0xFF0F9D8A)
    val TealContainer = Color(0xFFE5F6F3)
    val VerifiedBlue = Color(0xFF1D9BF0)
    val Warning = Color(0xFFB45309)
    val WarningContainer = Color(0xFFFFF4E5)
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
        surfaceVariant = Color(0xFFF3F4F6),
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
