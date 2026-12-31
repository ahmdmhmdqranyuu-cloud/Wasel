package com.aistudio.wasel.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BreakfastDining
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CarRepair
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RollerSkating
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.ui.theme.WaselBrandColors

data class WaselCategorySeed(
    val slug: String,
    val nameAr: String,
    val nameEn: String,
    val iconKey: String,
)

/**
 * Full 33 commercial categories matching the Wasel reference catalog layout.
 */
val WASEL_COMMERCIAL_CATEGORIES: List<WaselCategorySeed> = listOf(
    WaselCategorySeed("meat_poultry", "اللحوم والدواجن", "Meat & Poultry", "meat"),
    WaselCategorySeed("seafood", "الأسماك", "Seafood", "fish"),
    WaselCategorySeed("drinks", "المشروبات", "Drinks", "drink"),
    WaselCategorySeed("pharmacy", "الصيدليات", "Pharmacies", "pharmacy"),
    WaselCategorySeed("cosmetics", "مستحضرات التجميل", "Cosmetics", "beauty"),
    WaselCategorySeed("bakery", "مخبوزات", "Bakery", "bakery"),
    WaselCategorySeed("accessories", "الإكسسوارات", "Accessories", "watch"),
    WaselCategorySeed("shoes", "الأحذية", "Shoes", "shoes"),
    WaselCategorySeed("baby", "مستلزمات أطفال", "Baby Care", "baby"),
    WaselCategorySeed("appliances", "الأجهزة المنزلية", "Home Appliances", "appliance"),
    WaselCategorySeed("electronics", "الإلكترونيات", "Electronics", "electronics"),
    WaselCategorySeed("sports", "رياضة", "Sports", "sports"),
    WaselCategorySeed("cleaning", "منظفات", "Cleaning", "cleaning"),
    WaselCategorySeed("herbs", "العطارة", "Herbs & Natural", "eco"),
    WaselCategorySeed("gifts", "هدايا", "Gifts", "gift"),
    WaselCategorySeed("sweets_bakery", "الحلويات والمخابز", "Sweets & Bakery", "sweets"),
    WaselCategorySeed("fast_food", "الوجبات السريعة", "Fast Food", "fastfood"),
    WaselCategorySeed("restaurants", "المطاعم", "Restaurants", "restaurant"),
    WaselCategorySeed("supermarket", "السوبر ماركت", "Supermarket", "supermarket"),
    WaselCategorySeed("grocery", "البقالة", "Grocery", "grocery"),
    WaselCategorySeed("fruits_veg", "الخضار والفاكهة", "Fruits & Veg", "cart"),
    WaselCategorySeed("coffee", "قهوة", "Coffee", "coffee"),
    WaselCategorySeed("spices", "توابل", "Spices", "spice"),
    WaselCategorySeed("cheese", "أجبان", "Cheese & Dairy", "dairy"),
    WaselCategorySeed("watches", "ساعات", "Watches", "watch"),
    WaselCategorySeed("homeware", "أدوات منزلية", "Homeware", "kitchen"),
    WaselCategorySeed("furniture", "أثاث", "Furniture", "furniture"),
    WaselCategorySeed("clothing", "الملابس", "Clothing", "clothing"),
    WaselCategorySeed("bags", "حقائب", "Bags", "bag"),
    WaselCategorySeed("toys", "ألعاب", "Toys", "toys"),
    WaselCategorySeed("auto_parts", "قطع غيار سيارات", "Auto Parts", "auto"),
    WaselCategorySeed("agriculture", "زراعة", "Agriculture", "plant"),
    WaselCategorySeed("stationery", "أدوات مكتبية", "Stationery", "stationery"),
)

fun waselCategoryIconFor(keyOrName: String): ImageVector {
    val k = keyOrName.lowercase()
    return when {
        k.contains("meat") || k.contains("لحوم") || k.contains("دواجن") -> Icons.Rounded.LunchDining
        k.contains("fish") || k.contains("sea") || k.contains("أسماك") || k.contains("سمك") -> Icons.Rounded.SetMeal
        k.contains("coffee") || k.contains("قهوة") -> Icons.Rounded.Coffee
        k.contains("drink") || k.contains("مشروب") -> Icons.Rounded.LocalCafe
        k.contains("pharm") || k.contains("صيدل") -> Icons.Rounded.LocalPharmacy
        k.contains("beauty") || k.contains("cosmetic") || k.contains("perfume") || k.contains("تجميل") || k.contains("عطور") -> Icons.Rounded.Spa
        k.contains("sweet") || k.contains("حلوي") -> Icons.Rounded.Icecream
        k.contains("bakery") || k.contains("مخبوز") || k.contains("خبز") -> Icons.Rounded.BakeryDining
        k.contains("watch") || k.contains("ساعات") || k.contains("إكسسوار") || k.contains("اكسسوار") -> Icons.Rounded.Watch
        k.contains("shoe") || k.contains("أحذية") || k.contains("احذية") -> Icons.Rounded.RollerSkating
        k.contains("baby") || k.contains("أطفال") || k.contains("اطفال") -> Icons.Rounded.ChildCare
        k.contains("appliance") || k.contains("أجهزة") || k.contains("اجهزة") -> Icons.Rounded.Kitchen
        k.contains("phone") || k.contains("هاتف") || k.contains("جوال") -> Icons.Rounded.Smartphone
        k.contains("electronic") || k.contains("إلكترون") || k.contains("الكترون") -> Icons.Rounded.Devices
        k.contains("sport") || k.contains("رياض") -> Icons.Rounded.FitnessCenter
        k.contains("clean") || k.contains("منظف") -> Icons.Rounded.CleaningServices
        k.contains("spice") || k.contains("توابل") -> Icons.Rounded.AutoAwesome
        k.contains("herb") || k.contains("eco") || k.contains("عطار") -> Icons.Rounded.Eco
        k.contains("gift") || k.contains("هدايا") -> Icons.Rounded.CardGiftcard
        k.contains("fast") || k.contains("وجبات سريعة") || k.contains("برجر") -> Icons.Rounded.Fastfood
        k.contains("restaurant") || k.contains("مطاعم") || k.contains("مطعم") -> Icons.Rounded.Restaurant
        k.contains("supermarket") || k.contains("سوبر") -> Icons.Rounded.LocalGroceryStore
        k.contains("grocery") || k.contains("بقالة") -> Icons.Rounded.ShoppingBasket
        k.contains("fruit") || k.contains("veg") || k.contains("خضار") || k.contains("خضير") || k.contains("فاكه") || k == "cart" -> Icons.Rounded.ShoppingCart
        k.contains("cheese") || k.contains("dairy") || k.contains("أجبان") || k.contains("اجبان") -> Icons.Rounded.BreakfastDining
        k.contains("furniture") || k.contains("أثاث") || k.contains("اثاث") -> Icons.Rounded.Chair
        k.contains("homeware") || k.contains("kitchen") || k.contains("أدوات منزل") -> Icons.Rounded.Kitchen
        k.contains("bag") || k.contains("حقائب") || k.contains("شنط") -> Icons.Rounded.WorkOutline
        k.contains("cloth") || k.contains("ملابس") -> Icons.Rounded.Checkroom
        k.contains("toy") || k.contains("ألعاب") || k.contains("العاب") -> Icons.Rounded.Toys
        k.contains("auto") || k.contains("car") || k.contains("سيارات") || k.contains("قطع غيار") -> Icons.Rounded.CarRepair
        k.contains("plant") || k.contains("agri") || k.contains("زراع") -> Icons.Rounded.Agriculture
        k.contains("stationery") || k.contains("مكتب") -> Icons.Rounded.EditNote
        k.contains("med") -> Icons.Rounded.Medication
        k.contains("tool") -> Icons.Rounded.Build
        k.contains("grass") -> Icons.Rounded.Grass
        k.contains("bag_shop") -> Icons.Rounded.ShoppingBag
        else -> Icons.Rounded.Storefront
    }
}

/**
 * Top vivid orange gradient header bar matching the Wasel reference image:
 * Role icon + title on Start, optional frosted translucent "تبديل التطبيق" pill button on End.
 */
@Composable
fun WaselGradientHeaderBar(
    title: String,
    icon: ImageVector,
    switchLabel: String = "تبديل التطبيق",
    onSwitchApp: (() -> Unit)? = null,
    applyStatusBarsPadding: Boolean = false,
    accentStart: Color = WaselBrandColors.BrandOrangeBright,
    accentEnd: Color = WaselBrandColors.BrandOrangeDeep,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp), spotColor = accentEnd.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(accentStart, WaselBrandColors.BrandOrange, accentEnd),
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (trailingContent != null) {
                trailingContent()
            } else if (onSwitchApp != null) {
                Surface(
                    onClick = onSwitchApp,
                    color = Color.White.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.60f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("switch_app_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = switchLabel,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = switchLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Glossy 3D-shaded orange/amber icon with soft warm ground ellipse shadow underneath,
 * matching the visual aesthetic of the 33 commercial categories screenshot.
 */
@Composable
fun GlossyOrangeIcon(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val orangeBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFB74D),
                Color(0xFFFF7A1A),
                Color(0xFFF25C05),
                Color(0xFFB93800),
            ),
        )
    }
    Box(
        modifier = modifier.size(width = size + 10.dp, height = size + 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Warm soft ground puddle shadow
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = size * 0.92f, height = 10.dp),
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF25C05).copy(alpha = 0.24f),
                        Color(0xFFFF9800).copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    radius = this.size.width / 2f,
                ),
                topLeft = Offset.Zero,
                size = Size(this.size.width, this.size.height),
            )
        }

        // 3D Gradient-filled glossy vector icon
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = WaselBrandColors.BrandOrange,
            modifier = Modifier
                .size(size)
                .offset(y = (-2).dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = orangeBrush, blendMode = BlendMode.SrcIn)
                    }
                },
        )
    }
}

/**
 * White rounded commercial category card used in the 3-column "الأقسام التجارية" grid.
 */
@Composable
fun GlossyOrangeCategoryCard(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) WaselBrandColors.BrandPeach else Color.White,
        shadowElevation = if (selected) 3.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) WaselBrandColors.BrandOrange else Color(0xFFECECEE),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            GlossyOrangeIcon(
                icon = icon,
                contentDescription = label,
                size = 44.dp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) WaselBrandColors.BrandOrangeDeep else WaselBrandColors.Ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp,
            )
        }
    }
}

/**
 * Section header with large ExtraBold title and subtle orange underline accent bar.
 */
@Composable
fun WaselSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = WaselBrandColors.Ink,
                fontWeight = FontWeight.ExtraBold,
            )
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(WaselBrandColors.BrandOrange, Color(0xFFFFB07C)),
                        ),
                    ),
            )
        }
        trailing?.invoke()
    }
}

/**
 * Bottom 5-slot white navigation bar matching the reference image:
 * Active item renders inside a vivid orange capsule pill with white icon + bold orange text label.
 */
@Composable
fun WaselPillBottomBar(
    items: List<BrandNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    applyNavigationBarsPadding: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 10.dp,
        border = BorderStroke(0.75.dp, Color(0xFFECECEE)),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            items.forEachIndexed { idx, item ->
                val selected = selectedIndex == idx
                val textTint = if (selected) WaselBrandColors.BrandOrange else Color(0xFF5A6169)
                val iconTint = if (selected) Color.White else Color(0xFF6B7280)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 30.dp),
                            onClick = { onSelect(idx) },
                        )
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(if (selected) 56.dp else 44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    WaselBrandColors.BrandOrangeBright,
                                                    WaselBrandColors.BrandOrangeDeep,
                                                ),
                                            ),
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.activeIcon else item.icon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (item.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 2.dp, y = (-3).dp)
                                    .clip(CircleShape)
                                    .background(WaselBrandColors.BrandOrange)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 12.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = textTint,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
