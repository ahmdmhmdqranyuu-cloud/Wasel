package com.aistudio.wasel.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.R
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
 * Returns the crisp 3D photorealistic studio drawable resource for each of the
 * 33 commercial categories extracted from the Wasel reference catalog.
 */
fun waselCategoryDrawableRes(keyOrName: String): Int? {
    val k = keyOrName.lowercase()
    return when {
        k.contains("meat_poultry") || k.contains("meat") || k.contains("لحوم") || k.contains("دواجن") -> R.drawable.cat_meat_poultry
        k.contains("seafood") || k.contains("fish") || k.contains("أسماك") || k.contains("سمك") -> R.drawable.cat_seafood
        k.contains("coffee") || k.contains("قهوة") -> R.drawable.cat_coffee
        k.contains("drinks") || k.contains("drink") || k.contains("مشروب") -> R.drawable.cat_drinks
        k.contains("pharmacy") || k.contains("pharm") || k.contains("صيدل") -> R.drawable.cat_pharmacy
        k.contains("cosmetics") || k.contains("beauty") || k.contains("perfume") || k.contains("تجميل") || k.contains("عطور") -> R.drawable.cat_cosmetics
        k.contains("sweets_bakery") || k.contains("sweet") || k.contains("حلوي") -> R.drawable.cat_sweets_bakery
        k.contains("bakery") || k.contains("مخبوز") || k.contains("خبز") -> R.drawable.cat_bakery
        k.contains("watches") || k.contains("watch") || k.contains("ساعات") -> R.drawable.cat_watches
        k.contains("accessories") || k.contains("إكسسوار") || k.contains("اكسسوار") -> R.drawable.cat_accessories
        k.contains("shoes") || k.contains("shoe") || k.contains("أحذية") || k.contains("احذية") -> R.drawable.cat_shoes
        k.contains("baby") || k.contains("أطفال") || k.contains("اطفال") -> R.drawable.cat_baby
        k.contains("appliances") || k.contains("appliance") || k.contains("الأجهزة") || k.contains("أجهزة منزلية") -> R.drawable.cat_appliances
        k.contains("electronics") || k.contains("electronic") || k.contains("إلكترون") || k.contains("الكترون") -> R.drawable.cat_electronics
        k.contains("sports") || k.contains("sport") || k.contains("رياض") -> R.drawable.cat_sports
        k.contains("cleaning") || k.contains("clean") || k.contains("منظف") -> R.drawable.cat_cleaning
        k.contains("spices") || k.contains("spice") || k.contains("توابل") -> R.drawable.cat_spices
        k.contains("herbs") || k.contains("herb") || k.contains("عطار") -> R.drawable.cat_herbs
        k.contains("gifts") || k.contains("gift") || k.contains("هدايا") -> R.drawable.cat_gifts
        k.contains("fast_food") || k.contains("fast") || k.contains("وجبات سريعة") || k.contains("برجر") -> R.drawable.cat_fast_food
        k.contains("restaurants") || k.contains("restaurant") || k.contains("مطاعم") || k.contains("مطعم") -> R.drawable.cat_restaurants
        k.contains("supermarket") || k.contains("سوبر") -> R.drawable.cat_supermarket
        k.contains("grocery") || k.contains("بقالة") -> R.drawable.cat_grocery
        k.contains("fruits_veg") || k.contains("fruit") || k.contains("veg") || k.contains("خضار") || k.contains("خضير") || k.contains("فاكه") -> R.drawable.cat_fruits_veg
        k.contains("cheese") || k.contains("dairy") || k.contains("أجبان") || k.contains("اجبان") -> R.drawable.cat_cheese
        k.contains("homeware") || k.contains("أدوات منزل") -> R.drawable.cat_homeware
        k.contains("furniture") || k.contains("أثاث") || k.contains("اثاث") -> R.drawable.cat_furniture
        k.contains("clothing") || k.contains("cloth") || k.contains("ملابس") -> R.drawable.cat_clothing
        k.contains("bags") || k.contains("bag") || k.contains("حقائب") || k.contains("شنط") -> R.drawable.cat_bags
        k.contains("toys") || k.contains("toy") || k.contains("ألعاب") || k.contains("العاب") -> R.drawable.cat_toys
        k.contains("auto_parts") || k.contains("auto") || k.contains("قطع غيار") || k.contains("سيارات") -> R.drawable.cat_auto_parts
        k.contains("agriculture") || k.contains("agri") || k.contains("plant") || k.contains("زراع") -> R.drawable.cat_agriculture
        k.contains("stationery") || k.contains("مكتب") -> R.drawable.cat_stationery
        else -> null
    }
}

val WaselWarmSurfaceBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFEADAC0),
            Color(0xFFF3E7D2),
            Color(0xFFFAF0DE),
        ),
    )

/**
 * Reusable warm beige 3D surface modifier:
 * soft warm drop shadow + vertical ivory-to-beige body gradient + top-highlight bevel border.
 */
fun Modifier.wasel3DCard(
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp,
    topColor: Color = Color(0xFFFFF8EC),
    bottomColor: Color = Color(0xFFEAD9BE),
    borderTop: Color = Color(0xFFFFFDF6),
    borderBottom: Color = Color(0xFFC8AC86),
    shadowColor: Color = Color(0xFF8C6239),
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = shadowColor.copy(alpha = 0.24f),
        spotColor = shadowColor.copy(alpha = 0.34f),
    )
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
        ),
        shape = shape,
    )
    .border(
        width = 1.2.dp,
        brush = Brush.verticalGradient(
            colors = listOf(borderTop, borderBottom),
        ),
        shape = shape,
    )

/**
 * Reusable tactile 3D warm beige card container used across Customer, Merchant, and Driver apps.
 */
@Composable
fun Wasel3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp,
    topColor: Color = Color(0xFFFFF8EC),
    bottomColor: Color = Color(0xFFECDBC1),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .wasel3DCard(
                shape = shape,
                elevation = elevation,
                topColor = topColor,
                bottomColor = bottomColor,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        content()
    }
}

/**
 * Glossy 3D raised rounded icon badge with top specular highlight and warm shadow.
 */
@Composable
fun Wasel3DIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    accentColor: Color = WaselBrandColors.BrandOrange,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    val badgeShape = RoundedCornerShape(size * 0.32f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 5.dp,
                shape = badgeShape,
                spotColor = accentColor.copy(alpha = 0.42f),
                ambientColor = accentColor.copy(alpha = 0.25f),
            )
            .clip(badgeShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.90f),
                        accentColor,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        accentColor.copy(alpha = 0.15f),
                    ),
                ),
                shape = badgeShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFFFFFBF4),
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Tactile 3D KPI stat tile used inside all role-specific dashboards and profile screens.
 */
@Composable
fun Wasel3DStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = WaselBrandColors.BrandOrange,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Wasel3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Wasel3DIconBadge(
                    icon = icon,
                    accentColor = accentColor,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = WaselBrandColors.Muted,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = WaselBrandColors.Ink,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Top vivid 3D orange gradient header bar.
 * App-switcher button has been intentionally removed from all three apps.
 */
@Composable
fun WaselGradientHeaderBar(
    title: String,
    icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") switchLabel: String = "",
    @Suppress("UNUSED_PARAMETER") onSwitchApp: (() -> Unit)? = null,
    applyStatusBarsPadding: Boolean = false,
    accentStart: Color = WaselBrandColors.BrandOrangeBright,
    accentEnd: Color = WaselBrandColors.BrandOrangeDeep,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val headerShape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = headerShape,
                spotColor = accentEnd.copy(alpha = 0.40f),
                ambientColor = accentEnd.copy(alpha = 0.25f),
            )
            .clip(headerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF8F2B), accentStart, accentEnd),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color(0xFFA83700).copy(alpha = 0.35f)),
                ),
                shape = headerShape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFFFFFBF4),
                        modifier = Modifier.size(21.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFFBF4),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            trailingContent?.invoke()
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
 * White rounded commercial category card matching the Wasel reference images:
 * Crisp photorealistic 3D isolated category illustration over pure white card with bold Arabic label.
 * Set [compact] = true for the 4-column home grid, false for the 3-column full categories grid.
 */
@Composable
fun GlossyOrangeCategoryCard(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    imageRes: Int? = null,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resolvedImage = imageRes ?: waselCategoryDrawableRes(label)
    val cardHeight = if (compact) 98.dp else 112.dp
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .wasel3DCard(
                shape = cardShape,
                elevation = if (selected) 7.dp else 4.dp,
                topColor = if (selected) Color(0xFFFFEFE0) else Color(0xFFFFF9EE),
                bottomColor = if (selected) Color(0xFFF5D5B2) else Color(0xFFEDE0C8),
                borderTop = if (selected) Color(0xFFFFB266) else Color(0xFFFFFDF6),
                borderBottom = if (selected) WaselBrandColors.BrandOrange else Color(0xFFC9AE89),
            )
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 5.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                if (resolvedImage != null) {
                    Image(
                        painter = painterResource(id = resolvedImage),
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                    )
                } else {
                    GlossyOrangeIcon(
                        icon = icon,
                        contentDescription = label,
                        size = if (compact) 36.dp else 44.dp,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = if (selected) WaselBrandColors.BrandOrangeDeep else WaselBrandColors.Ink,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (compact) 11.sp else 12.5.sp,
                lineHeight = 14.sp,
                modifier = Modifier.fillMaxWidth(),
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
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = WaselBrandColors.Ink,
                fontWeight = FontWeight.ExtraBold,
            )
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFF7A00), Color(0xFFFFC18A), Color.Transparent),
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
    val barShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = barShape,
                ambientColor = Color(0xFF8C6239).copy(alpha = 0.25f),
                spotColor = Color(0xFF6B4728).copy(alpha = 0.35f),
            )
            .clip(barShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF8EC), Color(0xFFE7D6BC)),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFDF6), Color(0xFFC8AC86)),
                ),
                shape = barShape,
            ),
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (selected) {
                                Modifier
                                    .shadow(7.dp, RoundedCornerShape(18.dp), spotColor = WaselBrandColors.BrandOrange.copy(alpha = 0.48f))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFFFF962E),
                                                Color(0xFFFF5E00),
                                                Color(0xFFD94600),
                                            ),
                                        ),
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.65f), Color(0xFF9C3200).copy(alpha = 0.35f)),
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                            } else {
                                Modifier
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = if (selected) Color(0xFFFFFBF4) else WaselBrandColors.BrandOrange),
                            onClick = { onSelect(idx) },
                        )
                        .padding(vertical = 6.dp)
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (selected) item.activeIcon else item.icon,
                            contentDescription = item.label,
                            tint = if (selected) Color(0xFFFFFBF4) else WaselBrandColors.Muted,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(24.dp),
                        )
                        if (item.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFFFFB020) else Color(0xFFFF5200))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                    color = Color(0xFFFFFBF4),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 12.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color(0xFFFFFBF4) else WaselBrandColors.Muted,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
