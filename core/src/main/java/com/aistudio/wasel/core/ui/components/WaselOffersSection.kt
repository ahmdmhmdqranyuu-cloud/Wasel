package com.aistudio.wasel.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.R
import com.aistudio.wasel.core.ui.theme.WaselBrandColors

/**
 * Pixel-faithful replica of the Wasel Home "العروض" section from the reference mockup:
 * - Section header ("العروض" + "عرض الكل <")
 * - Full-width orange hero promo banner ("خصومات حتى 50%" supermarket basket)
 * - Two side-by-side promo sub-cards ("مستحضرات التجميل -40%" and "عروض الأحذية -30%")
 * - Pager dots indicator below
 */
@Composable
fun WaselOffersShowcase(
    isRtl: Boolean = true,
    onViewAllOffers: () -> Unit,
    onSelectSupermarket: () -> Unit,
    onSelectCosmetics: () -> Unit,
    onSelectShoes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { 4 })

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Section header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isRtl) "العروض" else "Offers",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = WaselBrandColors.Ink,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewAllOffers)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("offers_view_all"),
            ) {
                Text(
                    text = if (isRtl) "عرض الكل" else "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF9C8D82),
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = Color(0xFF9C8D82),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Hero orange promo pager (slide 0 = Supermarket -50%, slide 1..3 alternate featured offers)
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
        ) { page ->
            when (page) {
                0 -> SupermarketHeroBanner(isRtl = isRtl, onClick = onSelectSupermarket)
                1 -> SecondaryHeroBanner(
                    title = if (isRtl) "تألقي بعروض\nالتجميل" else "Beauty\nDeals",
                    highlight = if (isRtl) "حتى 40%" else "Up to 40%",
                    subtitle = if (isRtl) "عطور ومنتجات عناية أصلية" else "Original perfumes & skincare",
                    badge = "-40%",
                    cta = if (isRtl) "اكتشف" else "Explore",
                    imageRes = R.drawable.promo_cosmetics,
                    darkStart = Color(0xFF8C5A34),
                    darkEnd = Color(0xFF6B3E20),
                    onClick = onSelectCosmetics,
                )
                2 -> SecondaryHeroBanner(
                    title = if (isRtl) "عروض الأحذية\nالرياضية" else "Sneaker\nSavings",
                    highlight = if (isRtl) "حتى 30%" else "Up to 30%",
                    subtitle = if (isRtl) "أحدث الموديلات بأسعار مميزة" else "Latest styles at top prices",
                    badge = "-30%",
                    cta = if (isRtl) "تسوق الآن" else "Shop now",
                    imageRes = R.drawable.promo_shoes,
                    darkStart = Color(0xFFFF881A),
                    darkEnd = Color(0xFFFF5200),
                    onClick = onSelectShoes,
                )
                else -> SecondaryHeroBanner(
                    title = if (isRtl) "وجبات سريعة\nومطاعم" else "Fast Food\n& Dining",
                    highlight = if (isRtl) "توصيل سريع" else "Fast Delivery",
                    subtitle = if (isRtl) "اطلب وجبتك المفضلة الآن" else "Order your favorite meal now",
                    badge = "-25%",
                    cta = if (isRtl) "اطلب الآن" else "Order now",
                    imageRes = R.drawable.img_promo_burger,
                    darkStart = Color(0xFFDD4300),
                    darkEnd = Color(0xFFFF7A00),
                    onClick = onViewAllOffers,
                )
            }
        }

        // Two side-by-side promo sub-cards (exact match to reference Image 2!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Start card (Right in RTL): Cosmetics -40% dark luxury card
            PromoSubCard(
                title = if (isRtl) "مستحضرات\nالتجميل" else "Cosmetics\n& Beauty",
                subtitle = if (isRtl) "خصم يصل إلى 40%" else "Up to 40% off",
                badge = "-40%",
                ctaLabel = if (isRtl) "اكتشف" else "Explore",
                imageRes = R.drawable.promo_cosmetics,
                isDark = true,
                onClick = onSelectCosmetics,
                modifier = Modifier
                    .weight(1f)
                    .testTag("promo_sub_cosmetics"),
            )
            // End card (Left in RTL): Shoes -30% soft warm cream card
            PromoSubCard(
                title = if (isRtl) "عروض\nالأحذية" else "Shoes\nOffers",
                subtitle = if (isRtl) "خصم يصل إلى 30%" else "Up to 30% off",
                badge = "-30%",
                ctaLabel = if (isRtl) "اكتشف" else "Explore",
                imageRes = R.drawable.promo_shoes,
                isDark = false,
                onClick = onSelectShoes,
                modifier = Modifier
                    .weight(1f)
                    .testTag("promo_sub_shoes"),
            )
        }

        // Pager dots indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { i ->
                val active = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (active) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) Color(0xFFFF6B00) else Color(0xFFDCD3CB)),
                )
            }
        }
    }
}

@Composable
private fun SupermarketHeroBanner(
    isRtl: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF9C5E2A).copy(alpha = 0.28f), spotColor = Color(0xFFD94600).copy(alpha = 0.36f))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFF4E00), Color(0xFFFF7A00), Color(0xFFFFA01C)),
                ),
            )
            .clickable(onClick = onClick)
            .testTag("promo_hero_supermarket"),
    ) {
        // Artwork anchored cleanly to the End side (Left in RTL)
        Image(
            painter = painterResource(id = R.drawable.promo_supermarket),
            contentDescription = if (isRtl) "عروض السوبر ماركت" else "Supermarket offers",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.56f)
                .fillMaxHeight(0.95f),
        )
        // Smooth radial/horizontal fade so text on Start (Right in RTL) sits on pure vivid orange
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFFFF5E00),
                        0.44f to Color(0xFFFF6B00).copy(alpha = 0.94f),
                        0.60f to Color(0xFFFF7A00).copy(alpha = 0.12f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )
        // Crisp -50% tilted red-on-white badge at top-end (top-left in RTL)
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, Color(0xFFFFE5D0)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .rotate(-6f),
        ) {
            Text(
                text = "-50%",
                color = Color(0xFFE52512),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        // Main Arabic/English promotional copy on Start (Right in RTL)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.56f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (isRtl) "خصومات" else "Discounts",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 27.sp,
                lineHeight = 30.sp,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (isRtl) "حتى" else "Up to",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                )
                Text(
                    text = "50%",
                    color = Color(0xFFFFE600),
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                )
            }
            Text(
                text = if (isRtl) "على تشكيلة مختارة من السوبر ماركت" else "On selected supermarket essentials",
                color = Color.White.copy(alpha = 0.96f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isRtl) "تسوق الآن" else "Shop now",
                        color = Color(0xFFFF5E00),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = Color(0xFFFF5E00),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryHeroBanner(
    title: String,
    highlight: String,
    subtitle: String,
    badge: String,
    cta: String,
    imageRes: Int,
    darkStart: Color,
    darkEnd: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = darkStart.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(darkStart, darkEnd)))
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.54f)
                .fillMaxHeight(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to darkStart,
                        0.45f to darkStart.copy(alpha = 0.90f),
                        0.72f to Color.Transparent,
                    ),
                ),
        )
        Surface(
            color = Color(0xFFFF4D12),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        ) {
            Text(
                text = badge,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.58f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp, lineHeight = 24.sp)
            Text(highlight, color = Color(0xFFFFE600), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Surface(color = Color(0xFFFFF8EC), shape = RoundedCornerShape(999.dp), shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(cta, color = Color(0xFFFF5E00), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = Color(0xFFFF5E00), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PromoSubCard(
    title: String,
    subtitle: String,
    badge: String,
    ctaLabel: String,
    imageRes: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFFA06D43), Color(0xFF7D4F2B)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFF3E0), Color(0xFFEFDBC0)))
    }
    val titleColor = if (isDark) Color(0xFFFFF8EE) else WaselBrandColors.Ink
    val subColor = if (isDark) Color(0xFFFFDE8A) else Color(0xFFD94600)

    Box(
        modifier = modifier
            .height(126.dp)
            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color(0xFF9A6B3E).copy(alpha = 0.24f), spotColor = Color(0xFFC2580A).copy(alpha = 0.28f))
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.54f)
                .fillMaxHeight(0.86f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to if (isDark) Color(0xFF7D4F2B) else Color(0xFFF3E2CA),
                        0.44f to if (isDark) Color(0xFF8C5B34).copy(alpha = 0.88f) else Color(0xFFF9ECE0).copy(alpha = 0.86f),
                        0.68f to Color.Transparent,
                    ),
                ),
        )
        Surface(
            color = Color(0xFFFF3D00),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) {
            Text(
                text = badge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.62f)
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                color = titleColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                maxLines = 2,
            )
            Text(
                text = subtitle,
                color = subColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Surface(
                color = Color(0xFFFF6600),
                shape = RoundedCornerShape(999.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = ctaLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
