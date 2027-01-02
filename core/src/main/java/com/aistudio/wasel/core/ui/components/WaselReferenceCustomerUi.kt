package com.aistudio.wasel.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.R
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import kotlinx.coroutines.delay

/**
 * Circular quick-category item matching the customer reference screen strip.
 */
data class RefCircularCategory(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val imageRes: Int?,
    val fallbackIcon: ImageVector,
    val tintBg: Color,
    val keywords: List<String>,
)

val WASEL_REF_CIRCULAR_CATEGORIES: List<RefCircularCategory> = listOf(
    RefCircularCategory(
        id = "restaurants",
        labelAr = "مطاعم",
        labelEn = "Restaurants",
        imageRes = R.drawable.cat_restaurants,
        fallbackIcon = waselCategoryIconFor("restaurant"),
        tintBg = Color(0xFFF6E3CE),
        keywords = listOf("restaurant", "مطعم", "مطاعم", "مشويات", "شاورما", "grill", "food", "طعام", "وجب", "fast_food"),
    ),
    RefCircularCategory(
        id = "supermarket",
        labelAr = "سوبر ماركت",
        labelEn = "Market",
        imageRes = R.drawable.cat_supermarket,
        fallbackIcon = waselCategoryIconFor("supermarket"),
        tintBg = Color(0xFFE3EFDC),
        keywords = listOf("supermarket", "grocery", "سوبر", "بقال", "ماركت", "خضار", "فاكه", "market"),
    ),
    RefCircularCategory(
        id = "burger",
        labelAr = "برجر",
        labelEn = "Burger",
        imageRes = R.drawable.cat_fast_food,
        fallbackIcon = waselCategoryIconFor("burger"),
        tintBg = Color(0xFFF7E2CE),
        keywords = listOf("burger", "برجر", "fast", "وجبات سريعة", "ساندويتش", "sandwich"),
    ),
    RefCircularCategory(
        id = "pizza",
        labelAr = "بيتزا",
        labelEn = "Pizza",
        imageRes = R.drawable.img_food_pizza,
        fallbackIcon = waselCategoryIconFor("fast_food"),
        tintBg = Color(0xFFF7E9CF),
        keywords = listOf("pizza", "بيتزا", "إيطالي", "italian", "باستا", "pasta", "معجنات"),
    ),
    RefCircularCategory(
        id = "sushi",
        labelAr = "سوشي",
        labelEn = "Sushi",
        imageRes = R.drawable.cat_seafood,
        fallbackIcon = waselCategoryIconFor("fish"),
        tintBg = Color(0xFFF6DDD5),
        keywords = listOf("sushi", "سوشي", "أسماك", "سمك", "بحري", "seafood", "آسيوي", "asian"),
    ),
    RefCircularCategory(
        id = "drinks",
        labelAr = "قهوة ومشروبات",
        labelEn = "Coffee",
        imageRes = R.drawable.cat_coffee,
        fallbackIcon = waselCategoryIconFor("coffee"),
        tintBg = Color(0xFFEDE1D2),
        keywords = listOf("coffee", "drink", "cafe", "قهو", "مشروب", "كافي", "عصير", "شاي", "مقهى"),
    ),
    RefCircularCategory(
        id = "pharmacy",
        labelAr = "صيدلية",
        labelEn = "Pharmacy",
        imageRes = R.drawable.cat_pharmacy,
        fallbackIcon = waselCategoryIconFor("pharmacy"),
        tintBg = Color(0xFFE9E0EE),
        keywords = listOf("pharm", "med", "صيدل", "دواء", "علاج", "صحة", "تجميل", "beauty", "cosmetic"),
    ),
    RefCircularCategory(
        id = "gifts",
        labelAr = "هدايا",
        labelEn = "Gifts",
        imageRes = R.drawable.cat_gifts,
        fallbackIcon = waselCategoryIconFor("gift"),
        tintBg = Color(0xFFF4E0E2),
        keywords = listOf("gift", "flower", "هدي", "هدايا", "ورد", "زهور", "تغليف"),
    ),
    RefCircularCategory(
        id = "bakery",
        labelAr = "مخبوزات",
        labelEn = "Bakery",
        imageRes = R.drawable.cat_bakery,
        fallbackIcon = waselCategoryIconFor("bakery"),
        tintBg = Color(0xFFF4E4CE),
        keywords = listOf("bakery", "sweet", "مخبز", "مخبوز", "حلويات", "كيك", "معجنات", "فرن"),
    ),
    RefCircularCategory(
        id = "cosmetics",
        labelAr = "تجميل وعطور",
        labelEn = "Cosmetics",
        imageRes = R.drawable.cat_cosmetics,
        fallbackIcon = waselCategoryIconFor("cosmetics"),
        tintBg = Color(0xFFF2E2E8),
        keywords = listOf("cosmetic", "beauty", "perfume", "تجميل", "عطور", "مكياج", "عناية"),
    ),
    RefCircularCategory(
        id = "meat_poultry",
        labelAr = "لحوم ودواجن",
        labelEn = "Meat",
        imageRes = R.drawable.cat_meat_poultry,
        fallbackIcon = waselCategoryIconFor("meat"),
        tintBg = Color(0xFFF5DDD6),
        keywords = listOf("meat", "poultry", "لحم", "لحوم", "دواجن", "جزار"),
    ),
    RefCircularCategory(
        id = "fruits_veg",
        labelAr = "خضار وفاكهة",
        labelEn = "Produce",
        imageRes = R.drawable.cat_fruits_veg,
        fallbackIcon = waselCategoryIconFor("fruit"),
        tintBg = Color(0xFFE3EFDC),
        keywords = listOf("fruit", "veg", "خضار", "فاكه", "فواكه", "طازج"),
    ),
)

/**
 * Matches a selected circular category against a store's categoryId / name / description
 * so tapping "مطاعم" shows all restaurants, "صيدلية" shows all pharmacies, etc.
 */
fun waselStoreMatchesRefCategory(
    selectedCatId: String?,
    storeCategoryId: String,
    storeName: String,
    storeDesc: String,
): Boolean {
    if (selectedCatId.isNullOrBlank()) return true
    val sel = selectedCatId.trim().lowercase()
    if (storeCategoryId.equals(sel, ignoreCase = true)) return true
    val haystack = "${storeCategoryId.lowercase()} ${storeName.lowercase()} ${storeDesc.lowercase()}"
    val ref = WASEL_REF_CIRCULAR_CATEGORIES.firstOrNull {
        it.id.equals(sel, ignoreCase = true) ||
            it.labelAr.equals(sel, ignoreCase = true) ||
            it.keywords.any { k -> sel.contains(k.lowercase()) }
    }
    if (ref != null) {
        return ref.keywords.any { kw -> haystack.contains(kw.lowercase()) }
    }
    return haystack.contains(sel)
}

fun waselRefCategoryHeading(selectedCatId: String?, isRtl: Boolean = true): String {
    if (selectedCatId.isNullOrBlank()) return if (isRtl) "المطاعم القريبة منك" else "Nearby Restaurants"
    val ref = WASEL_REF_CIRCULAR_CATEGORIES.firstOrNull { it.id.equals(selectedCatId, ignoreCase = true) }
    if (!isRtl) return if (ref != null) "Nearby ${ref.labelEn}" else "Nearby Stores"
    return when (ref?.id) {
        "restaurants" -> "المطاعم القريبة منك"
        "pharmacy" -> "الصيدليات القريبة منك"
        "supermarket" -> "السوبر ماركت القريب منك"
        "burger" -> "مطاعم البرجر القريبة منك"
        "pizza" -> "مطاعم البيتزا القريبة منك"
        "sushi" -> "مطاعم السوشي والمأكولات البحرية"
        "drinks" -> "المقاهي والمشروبات القريبة"
        "gifts" -> "متاجر الهدايا القريبة منك"
        "bakery" -> "المخابز والحلويات القريبة"
        "cosmetics" -> "متاجر التجميل والعطور"
        "meat_poultry" -> "محلات اللحوم والدواجن"
        "fruits_veg" -> "محلات الخضار والفاكهة"
        null -> "المتاجر القريبة منك"
        else -> "متاجر ${ref.labelAr} القريبة"
    }
}

/**
 * Top Row matching the reference image exactly:
 * - Start (Right in RTL): Rounded glossy 3D orange app icon mark + brand name
 * - End (Left in RTL): Circular raised 3D Cart button (with orange badge) + Notifications Bell button
 */
@Composable
fun WaselReferenceTopBar(
    brandTitleEn: String = "Wasel",
    brandTitleAr: String = "واصل",
    cartCount: Int,
    unreadNotifs: Int,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Brand Icon + Stacked Name (Start / Right side in RTL)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(14.dp),
                        spotColor = WaselBrandColors.BrandOrangeDeep.copy(alpha = 0.45f),
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFF962E), Color(0xFFFF6200), Color(0xFFD94600)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.65f), Color(0xFFA03300).copy(alpha = 0.4f)),
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "W",
                    color = Color(0xFFFFFBF4),
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy((-4).dp)) {
                Text(
                    text = brandTitleEn,
                    color = Color(0xFFFF6200),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                )
                Text(
                    text = brandTitleAr,
                    color = WaselBrandColors.Ink,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        // Cart + Notifications circular buttons (End / Left side in RTL)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Surface(
                    shape = CircleShape,
                    color = WaselBrandColors.SurfaceHighlight,
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.1.dp, WaselBrandColors.Border),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onCartClick,
                        modifier = Modifier.testTag("customer_header_cart"),
                    ) {
                        Icon(
                            Icons.Outlined.ShoppingCart,
                            contentDescription = "سلة المشتريات",
                            tint = WaselBrandColors.Ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                if (cartCount > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = 2.dp, y = (-2).dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5A00))
                            .border(1.5.dp, WaselBrandColors.SurfaceHighlight, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (cartCount > 99) "99+" else "$cartCount",
                            color = Color(0xFFFFFBF4),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 12.sp,
                        )
                    }
                }
            }

            Box(contentAlignment = Alignment.TopEnd) {
                Surface(
                    shape = CircleShape,
                    color = WaselBrandColors.SurfaceHighlight,
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.1.dp, WaselBrandColors.Border),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("customer_header_notif"),
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "الإشعارات",
                            tint = WaselBrandColors.Ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                if (unreadNotifs > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = 0.dp, y = 0.dp)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5200))
                            .border(1.5.dp, WaselBrandColors.SurfaceHighlight, CircleShape),
                    )
                }
            }
        }
    }
}

/**
 * Second Row matching the reference image exactly:
 * - Start (Right in RTL): Orange location pin + "التوصيل إلى" + bold selected address + chevron
 * - End (Left in RTL): Soft peach 3D pill button "فلتر" with tune icon
 */
@Composable
fun WaselReferenceLocationFilterRow(
    locationLabel: String,
    subtitle: String = "التوصيل إلى",
    filterActive: Boolean,
    filterLabel: String = "فلتر",
    onLocationClick: () -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onLocationClick)
                .padding(vertical = 4.dp)
                .testTag("customer_location_picker"),
        ) {
            Icon(
                Icons.Rounded.LocationOn,
                contentDescription = "موقع التوصيل",
                tint = WaselBrandColors.BrandOrange,
                modifier = Modifier.size(24.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = WaselBrandColors.Ink,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = WaselBrandColors.Ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Surface(
            color = if (filterActive) WaselBrandColors.BrandOrange else WaselBrandColors.BrandPeach,
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 4.dp,
            border = BorderStroke(
                1.dp,
                if (filterActive) Color.White.copy(alpha = 0.55f) else WaselBrandColors.Border,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onFilterClick)
                .testTag("filter_open_only"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = filterLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (filterActive) Color(0xFFFFFBF4) else WaselBrandColors.BrandOrangeDeep,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = "فلترة المنتجات والمتاجر",
                    tint = if (filterActive) Color(0xFFFFFBF4) else WaselBrandColors.BrandOrangeDeep,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

/**
 * Third Row matching the reference image exactly:
 * Full-width warm beige 3D pill search bar with orange search icon on Start (Right)
 * and solid glossy 3D orange microphone pill on End (Left).
 */
@Composable
fun WaselReferenceSearchBar(
    query: String,
    placeholder: String = "ابحث عن مطعم، وجبة، أو منتج...",
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    onMicClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(52.dp)
            .wasel3DCard(
                shape = RoundedCornerShape(999.dp),
                elevation = 5.dp,
                topColor = Color(0xFFFFFAF0),
                bottomColor = Color(0xFFEDE0CA),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "بحث",
                tint = WaselBrandColors.BrandOrange,
                modifier = Modifier.size(24.dp),
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WaselBrandColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = WaselBrandColors.Ink),
                    cursorBrush = SolidColor(WaselBrandColors.BrandOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("customer_search_clear"),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "مسح البحث",
                        tint = WaselBrandColors.Muted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(38.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(999.dp),
                        spotColor = WaselBrandColors.BrandOrangeDeep.copy(alpha = 0.45f),
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFF8F2B), Color(0xFFFF5E00), Color(0xFFE04800)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onMicClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = "بحث صوتي سريع",
                    tint = Color(0xFFFFFBF4),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Fourth Row matching the reference image exactly:
 * Horizontal scrollable strip of circular pastel 3D category discs side-by-side.
 */
@Composable
fun WaselCircularCategoryStrip(
    categories: List<RefCircularCategory> = WASEL_REF_CIRCULAR_CATEGORIES,
    selectedCategoryId: String?,
    isRtl: Boolean = true,
    onSelectCategory: (RefCircularCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(categories, key = { it.id }) { cat ->
            val selected = selectedCategoryId.equals(cat.id, ignoreCase = true)
            val label = if (isRtl) cat.labelAr else cat.labelEn
            Column(
                modifier = Modifier
                    .width(70.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectCategory(cat) }
                    .padding(vertical = 2.dp)
                    .testTag("home_cat_${cat.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .shadow(
                            elevation = if (selected) 7.dp else 4.dp,
                            shape = CircleShape,
                            spotColor = if (selected) WaselBrandColors.BrandOrange.copy(alpha = 0.42f) else Color(0xFF8C6239).copy(alpha = 0.28f),
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFFFFBF2),
                                    if (selected) WaselBrandColors.BrandPeach else cat.tintBg,
                                ),
                            ),
                        )
                        .border(
                            width = if (selected) 2.dp else 1.2.dp,
                            brush = Brush.verticalGradient(
                                if (selected) {
                                    listOf(Color(0xFFFFB266), WaselBrandColors.BrandOrange)
                                } else {
                                    listOf(Color(0xFFFFFDF6), Color(0xFFCBB290))
                                },
                            ),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cat.imageRes != null) {
                        val isPhoto = cat.imageRes == R.drawable.img_food_pizza
                        Image(
                            painter = painterResource(id = cat.imageRes),
                            contentDescription = label,
                            contentScale = if (isPhoto) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isPhoto) 0.dp else 6.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Icon(
                            imageVector = cat.fallbackIcon,
                            contentDescription = label,
                            tint = WaselBrandColors.BrandOrange,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) WaselBrandColors.BrandOrangeDeep else WaselBrandColors.Ink,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    fontSize = 11.5.sp,
                )
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) WaselBrandColors.BrandOrange else Color.Transparent),
                )
            }
        }
    }
}

private data class RefPromoSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val cta: String,
    val imageRes: Int,
    val categoryId: String,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
)

private val DEFAULT_REF_PROMO_SLIDES: List<RefPromoSlide> = listOf(
    RefPromoSlide(
        badge = "عرض خاص",
        title = "خصم 30%",
        subtitle = "على طلبك الأول",
        cta = "اطلب الآن",
        imageRes = R.drawable.img_promo_burger,
        categoryId = "restaurants",
        gradientStart = Color(0xFFFF861E),
        gradientMid = Color(0xFFFF5E00),
        gradientEnd = Color(0xFFE04400),
    ),
    RefPromoSlide(
        badge = "عروض السوبر ماركت",
        title = "خصم 50%",
        subtitle = "توصيل سريع لباب بيتك",
        cta = "تسوق الآن",
        imageRes = R.drawable.promo_supermarket,
        categoryId = "supermarket",
        gradientStart = Color(0xFFDF7A20),
        gradientMid = Color(0xFFC25711),
        gradientEnd = Color(0xFF8C3B0B),
    ),
    RefPromoSlide(
        badge = "عناية وجمال",
        title = "خصم 40%",
        subtitle = "على العطور والتجميل",
        cta = "اكتشف العرض",
        imageRes = R.drawable.promo_cosmetics,
        categoryId = "cosmetics",
        gradientStart = Color(0xFFA06D43),
        gradientMid = Color(0xFF86542E),
        gradientEnd = Color(0xFF663C1D),
    ),
    RefPromoSlide(
        badge = "أحدث الصيحات",
        title = "خصم 30%",
        subtitle = "على الأحذية والموضة",
        cta = "تسوق الموضة",
        imageRes = R.drawable.promo_shoes,
        categoryId = "gifts",
        gradientStart = Color(0xFFB56E3E),
        gradientMid = Color(0xFF945028),
        gradientEnd = Color(0xFF6E3818),
    ),
)

/**
 * Fifth Row matching the reference image exactly:
 * Vivid 3D discount carousel that AUTOMATICALLY scrolls every 3.5 seconds without dragging!
 */
@Composable
fun WaselAutoPromoCarousel(
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slides = DEFAULT_REF_PROMO_SLIDES
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(pagerState, isDragged) {
        if (!isDragged) {
            while (true) {
                delay(3500L)
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("promo_auto_carousel"),
        ) { page ->
            val slide = slides[page]
            val cardShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = cardShape,
                        spotColor = slide.gradientEnd.copy(alpha = 0.48f),
                        ambientColor = slide.gradientMid.copy(alpha = 0.25f),
                    )
                    .clip(cardShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(slide.gradientStart, slide.gradientMid, slide.gradientEnd),
                        ),
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.12f)),
                        ),
                        shape = cardShape,
                    )
                    .clickable { onSelectCategory(slide.categoryId) },
            ) {
                // Decorative swoosh curve & dot grid matching the reference banner
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val swoosh = Path().apply {
                        moveTo(size.width * 0.22f, size.height)
                        cubicTo(
                            size.width * 0.36f, size.height * 0.15f,
                            size.width * 0.65f, size.height * 0.05f,
                            size.width * 0.72f, size.height * 0.90f,
                        )
                        lineTo(size.width * 0.22f, size.height)
                        close()
                    }
                    drawPath(swoosh, color = Color.White.copy(alpha = 0.13f), style = Fill)

                    // Subtle circle accent
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = size.height * 0.22f,
                        center = Offset(size.width * 0.45f, size.height * 0.12f),
                    )

                    // Dot matrix on the top-left corner over the promo image (matching reference banner)
                    val dotSpacing = 14f
                    for (r in 0..2) {
                        for (c in 0..5) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.50f),
                                radius = 2.6f,
                                center = Offset(24f + c * dotSpacing, 24f + r * dotSpacing),
                            )
                        }
                    }
                }

                // End (Left in RTL): Appetizing promo image
                Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.46f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 88.dp, bottomStart = 88.dp)),
                )

                // Soft gradient feather so text side stays ultra-crisp
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.50f)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(slide.gradientMid.copy(alpha = 0.92f), Color.Transparent),
                            ),
                        ),
                )

                // Start (Right in RTL): Special Offer badge + Discount Title + Subtitle + CTA button
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.60f)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f)),
                    ) {
                        Text(
                            text = slide.badge,
                            color = Color(0xFFFFFBF4),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = slide.title,
                        color = Color(0xFFFFFBF4),
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = slide.subtitle,
                        color = Color(0xFFFFFBF4).copy(alpha = 0.95f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        color = Color(0xFFFFF8EC),
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = slide.cta,
                                color = WaselBrandColors.BrandOrangeDeep,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = WaselBrandColors.BrandOrangeDeep,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Smooth Page Indicator Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(slides.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .width(if (active) 22.dp else 7.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (active) WaselBrandColors.BrandOrange else WaselBrandColors.Border,
                        ),
                )
            }
        }
    }
}
