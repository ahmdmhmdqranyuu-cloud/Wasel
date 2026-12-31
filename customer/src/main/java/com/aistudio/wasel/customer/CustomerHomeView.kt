package com.aistudio.wasel.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.R as CoreR
import com.aistudio.wasel.core.model.CategoryDto
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

private fun categoryIconFor(idOrName: String): Pair<ImageVector, Color> = when {
    idOrName.contains("pizza", true) || idOrName.contains("بيتزا") -> Icons.Rounded.LocalPizza to Color(0xFFFFF0E0)
    idOrName.contains("burger", true) || idOrName.contains("برجر") -> Icons.Rounded.LunchDining to Color(0xFFFFEEE0)
    idOrName.contains("sushi", true) || idOrName.contains("سوشي") -> Icons.Rounded.SetMeal to Color(0xFFFFECE8)
    idOrName.contains("grocery", true) || idOrName.contains("سوبر") -> Icons.Rounded.LocalGroceryStore to Color(0xFFE9F7EE)
    idOrName.contains("coffee", true) || idOrName.contains("قهوة") || idOrName.contains("مشروب") -> Icons.Rounded.LocalCafe to Color(0xFFF3ECE6)
    idOrName.contains("pharm", true) || idOrName.contains("صيدل") -> Icons.Rounded.LocalPharmacy to Color(0xFFF0EBF8)
    idOrName.contains("gift", true) || idOrName.contains("هدايا") -> Icons.Rounded.CardGiftcard to Color(0xFFFDECEF)
    else -> Icons.Rounded.Restaurant to Color(0xFFFFF1E8)
}

private fun fallbackStoreImage(index: Int, categoryId: String): Int = when {
    categoryId.contains("pizza", true) -> CoreR.drawable.img_food_pizza
    categoryId.contains("burger", true) -> CoreR.drawable.img_food_burger
    index % 3 == 0 -> CoreR.drawable.img_food_shawarma
    index % 3 == 1 -> CoreR.drawable.img_food_pizza
    else -> CoreR.drawable.img_food_burger
}

@Composable
fun WassallyCustomerHomeScreen(
    state: CustomerUiState,
    onFilter: (String?, String) -> Unit,
    onOpenStore: (StoreDto) -> Unit,
    onBackFromStore: () -> Unit,
    onAddToCart: (StoreDto, com.aistudio.wasel.core.model.ProductDto) -> Unit,
    onChangeCartQty: (String, Int) -> Unit,
    onOpenCart: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAccount: () -> Unit,
    onTrackActiveOrder: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val activeStore = state.activeStore
    if (activeStore != null) {
        BackHandler { onBackFromStore() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WaselBrandColors.Background)
                .statusBarsPadding(),
        ) {
            CustomerHomeTab(
                state = state,
                onFilter = onFilter,
                onOpenStore = onOpenStore,
                onBackFromStore = onBackFromStore,
                onAddToCart = onAddToCart,
                onChangeCartQty = onChangeCartQty,
                onOpenCart = onOpenCart,
                onTrackActiveOrder = onTrackActiveOrder,
            )
        }
        return
    }

    var search by remember { mutableStateOf(state.searchQuery) }
    var openOnly by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }
    val cartCount = state.cart.values.sumOf { it.qty }
    val cartTotal = state.cart.values.sumOf { it.product.price * it.qty }
    val unreadNotifs = state.notifications.count { !it.isRead }
    val shownStores = remember(state.stores, openOnly) {
        if (openOnly) state.stores.filter { it.isOpen } else state.stores
    }
    val previewMode = LocalInspectionMode.current
    val promoPainter = if (previewMode) painterResource(CoreR.drawable.img_promo_burger) else null
    val activeOrder = state.orders.firstOrNull { it.status !in setOf("DELIVERED", "CANCELLED") }

    Box(modifier = Modifier.fillMaxSize().background(WaselBrandColors.Background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartCount > 0) 92.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // === TOP HEADER (White surface matching Wassally screenshot) ===
            item {
                Surface(
                    color = Color.White,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Brand Row + Action Circles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Brand Logo (Start / Right in RTL)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "W",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Wassally",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WaselBrandColors.BrandOrange,
                                        lineHeight = 18.sp,
                                    )
                                    Text(
                                        text = "وصلي",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WaselBrandColors.Ink,
                                        lineHeight = 15.sp,
                                    )
                                }
                            }

                            // Notification + Cart Icon Circles (End / Left in RTL)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFF6F6F8),
                                    border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        IconButton(
                                            onClick = onOpenAccount,
                                            modifier = Modifier.testTag("customer_header_notif"),
                                        ) {
                                            Icon(
                                                Icons.Rounded.NotificationsNone,
                                                contentDescription = "الإشعارات",
                                                tint = WaselBrandColors.Ink,
                                            )
                                        }
                                        if (unreadNotifs > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = (-6).dp, y = 6.dp)
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(WaselBrandColors.BrandOrange),
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFF6F6F8),
                                    border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        IconButton(
                                            onClick = onOpenCart,
                                            modifier = Modifier.testTag("customer_header_cart"),
                                        ) {
                                            Icon(
                                                Icons.Rounded.ShoppingCart,
                                                contentDescription = "السلة",
                                                tint = WaselBrandColors.Ink,
                                            )
                                        }
                                        if (cartCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = (-2).dp, y = 2.dp)
                                                    .clip(CircleShape)
                                                    .background(WaselBrandColors.BrandOrange)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                            ) {
                                                Text(
                                                    text = "$cartCount",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Delivery Location + Filter Pill Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = "عنوان التوصيل",
                                    tint = WaselBrandColors.BrandOrange,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = if (state.connectionState == BackendConnectionState.CONFIGURED_ONLINE) "التوصيل إلى • متصل" else "التوصيل إلى",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WaselBrandColors.Muted,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = state.orders.firstOrNull()?.deliveryAddress?.ifBlank { "اختر عنوان التوصيل" } ?: "اختر موقعك عند الطلب",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = WaselBrandColors.Ink,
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
                                color = if (openOnly) WaselBrandColors.BrandOrange else WaselBrandColors.BrandPeach,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { openOnly = !openOnly }
                                    .testTag("filter_open_only"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "فلتر المفتوح الآن",
                                        tint = if (openOnly) Color.White else WaselBrandColors.BrandOrange,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (openOnly) "مفتوح الآن" else "فلتر",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (openOnly) Color.White else WaselBrandColors.BrandOrange,
                                    )
                                }
                            }
                        }

                        // Rounded White Search Pill Bar with trailing orange mic/search tile
                        Surface(
                            color = Color(0xFFF6F6F8),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color(0xFFECECEE)),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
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
                                    modifier = Modifier.size(22.dp),
                                )
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (search.isEmpty()) {
                                        Text(
                                            text = "ابحث عن مطعم، وجبة، أو منتج...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WaselBrandColors.Muted,
                                            maxLines = 1,
                                        )
                                    }
                                    BasicTextField(
                                        value = search,
                                        onValueChange = {
                                            search = it
                                            onFilter(state.selectedCategoryId, it)
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = WaselBrandColors.Ink),
                                        cursorBrush = SolidColor(WaselBrandColors.BrandOrange),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("customer_search_input"),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WaselBrandColors.BrandOrange),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = "بحث سريع",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Horizontal Circular Categories Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularCategoryChip(
                                label = "الكل",
                                icon = Icons.Rounded.Restaurant,
                                bgColor = Color(0xFFFFF1E8),
                                selected = state.selectedCategoryId == null,
                                onClick = { onFilter(null, search) },
                                tag = "cat_all",
                            )
                            state.categories.forEach { cat ->
                                val (icon, bg) = categoryIconFor(cat.id + " " + cat.nameAr)
                                CircularCategoryChip(
                                    label = cat.nameAr,
                                    icon = icon,
                                    bgColor = bg,
                                    selected = state.selectedCategoryId == cat.id,
                                    onClick = { onFilter(cat.id, search) },
                                    tag = "cat_${cat.id}",
                                )
                            }
                        }
                    }
                }
            }

            state.errorMessage?.let { msg ->
                item {
                    ErrorBanner(
                        message = msg,
                        onDismiss = onDismissError,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // === HERO PROMO BANNER ===
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(156.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onFilter(null, "") },
                ) {
                    AsyncImage(
                        model = CoreR.drawable.img_promo_burger,
                        contentDescription = "عرض خاص",
                        placeholder = promoPainter,
                        error = promoPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Subtle right-side gradient scrim for crisp Arabic readability in RTL
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFDD4300).copy(alpha = 0.88f),
                                        Color(0xFFF25C05).copy(alpha = 0.35f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "عرض خاص",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "خصم 30%",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "على طلبك الأول",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.96f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "اطلب الآن",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WaselBrandColors.BrandOrange,
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = WaselBrandColors.BrandOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // === ACTIVE ORDER QUICK-TRACK BANNER ===
            if (activeOrder != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onTrackActiveOrder(activeOrder.id) }
                            .testTag("home_active_order_banner"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = WaselBrandColors.BrandPeach),
                        border = BorderStroke(1.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(WaselBrandColors.BrandOrange),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = Color.White)
                                }
                                Column {
                                    Text(
                                        text = "طلبك النشط من ${activeOrder.storeName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WaselBrandColors.Ink,
                                    )
                                    Text(
                                        text = "${GeoUtils.statusLabelAr(activeOrder.status)} • اضغط للتتبع الحي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WaselBrandColors.BrandOrange,
                                    )
                                }
                            }
                            StatusPill(activeOrder.status)
                        }
                    }
                }
            }

            // === SECTION HEADER: المطاعم القريبة منك ===
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "المطاعم القريبة منك",
                            style = MaterialTheme.typography.titleLarge,
                            color = WaselBrandColors.Ink,
                        )
                        Text(
                            text = "${shownStores.size} متجر متاح حولك",
                            style = MaterialTheme.typography.labelMedium,
                            color = WaselBrandColors.Muted,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenCategories() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "عرض الكل",
                            style = MaterialTheme.typography.labelLarge,
                            color = WaselBrandColors.BrandOrange,
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = WaselBrandColors.BrandOrange,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (shownStores.isEmpty() && !state.isLoading) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmptyStateCard(
                            title = "لا توجد متاجر مطابقة",
                            subtitle = "بمجرد اعتماد المتاجر من الإدارة ستظهر هنا مباشرة.",
                            icon = Icons.Rounded.Storefront,
                        )
                    }
                }
            } else {
                itemsIndexed(shownStores, key = { _, it -> it.id }) { idx, store ->
                    WassallyStoreCard(
                        store = store,
                        index = idx,
                        isFavorite = store.id in favoriteIds,
                        onToggleFavorite = {
                            favoriteIds = if (store.id in favoriteIds) favoriteIds - store.id else favoriteIds + store.id
                        },
                        onClick = { onOpenStore(store) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        // === FLOATING ORANGE CART SUMMARY BAR (exact match to screenshot) ===
        if (cartCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .clickable { onOpenCart() }
                    .testTag("floating_cart_bar"),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(WaselBrandColors.BrandOrangeDeep, WaselBrandColors.BrandOrangeBright),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.ShoppingCart,
                                        contentDescription = "السلة",
                                        tint = WaselBrandColors.BrandOrange,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .clip(CircleShape)
                                    .background(WaselBrandColors.Ink)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text("$cartCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column {
                            Text(
                                text = "عرض السلة",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "$cartCount منتجات • ${GeoUtils.formatCurrency(cartTotal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "إتمام الطلب",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaselBrandColors.BrandOrange,
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = WaselBrandColors.BrandOrange,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularCategoryChip(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Column(
        modifier = Modifier
            .width(66.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(if (selected) WaselBrandColors.BrandPeachStrong else bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) WaselBrandColors.BrandOrange else WaselBrandColors.Ink.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) WaselBrandColors.BrandOrange else WaselBrandColors.Ink,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) WaselBrandColors.BrandOrange else Color.Transparent),
        )
    }
}

@Composable
private fun WassallyStoreCard(
    store: StoreDto,
    index: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewMode = LocalInspectionMode.current
    val fallbackRes = fallbackStoreImage(index, store.categoryId)
    val previewPainter = if (previewMode) painterResource(fallbackRes) else null

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Store Thumbnail (Start / Right in RTL)
            Box(
                modifier = Modifier
                    .size(width = 118.dp, height = 112.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                AsyncImage(
                    model = store.coverUrl.ifBlank { fallbackRes },
                    contentDescription = store.nameAr,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Heart icon top-end (left side in RTL)
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .clickable(onClick = onToggleFavorite),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "مفضلة",
                            tint = if (isFavorite) WaselBrandColors.Danger else WaselBrandColors.Ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                // Bottom pill badge
                Surface(
                    color = if (store.isOpen) Color.White.copy(alpha = 0.95f) else Color(0xFFFEECEC),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = if (!store.isOpen) "مغلق" else if (store.featured == 1) "مميز" else "توصيل سريع",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!store.isOpen) WaselBrandColors.Danger else WaselBrandColors.BrandOrange,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            // Store Info Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = store.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = WaselBrandColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "موثّق",
                        tint = WaselBrandColors.VerifiedBlue,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "التقييم",
                        tint = WaselBrandColors.BrandOrange,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", store.ratingAvg),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = WaselBrandColors.Ink,
                    )
                    Text(
                        text = "(${store.ratingCount}) • ${store.openHours}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WaselBrandColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = store.descriptionAr.ifBlank { store.address },
                    style = MaterialTheme.typography.labelMedium,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    if (store.featured == 1) {
                        Surface(color = WaselBrandColors.BrandPeach, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WaselBrandColors.BrandOrange, modifier = Modifier.size(12.dp))
                                Text("الأكثر طلباً", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.BrandOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(color = WaselBrandColors.SuccessContainer, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = WaselBrandColors.Success, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (store.deliveryFee <= 0.0) "توصيل مجاني" else GeoUtils.formatCurrency(store.deliveryFee),
                                style = MaterialTheme.typography.labelSmall,
                                color = WaselBrandColors.Success,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Surface(color = Color(0xFFF3F4F6), shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = WaselBrandColors.Ink, modifier = Modifier.size(12.dp))
                            Text(
                                text = "${store.estimatedMinutes} د",
                                style = MaterialTheme.typography.labelSmall,
                                color = WaselBrandColors.Ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerCategoriesGridTab(
    categories: List<CategoryDto>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
) {
    val mergedCategories = remember(categories) {
        val seenNames = mutableSetOf<String>()
        val result = mutableListOf<Triple<String, String, String>>()
        categories.forEach { cat ->
            val key = cat.nameAr.trim()
            if (key.isNotEmpty() && seenNames.add(key)) {
                result.add(Triple(cat.id, cat.nameAr, "${cat.id} ${cat.nameAr} ${cat.iconKey}"))
            }
        }
        com.aistudio.wasel.core.ui.components.WASEL_COMMERCIAL_CATEGORIES.forEach { seed ->
            if (seenNames.add(seed.nameAr.trim())) {
                result.add(Triple(seed.slug, seed.nameAr, "${seed.iconKey} ${seed.nameAr} ${seed.slug}"))
            }
        }
        result
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselBrandColors.Background),
    ) {
        com.aistudio.wasel.core.ui.components.WaselGradientHeaderBar(
            title = "واصل - تطبيق العميل",
            icon = Icons.Rounded.ShoppingBag,
            applyStatusBarsPadding = true,
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(3) }) {
                com.aistudio.wasel.core.ui.components.WaselSectionTitle(
                    title = "الأقسام التجارية",
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            items(mergedCategories, key = { it.first }) { (id, nameAr, iconKey) ->
                val isSelected = selectedCategoryId == id
                com.aistudio.wasel.core.ui.components.GlossyOrangeCategoryCard(
                    label = nameAr,
                    icon = com.aistudio.wasel.core.ui.components.waselCategoryIconFor(iconKey),
                    selected = isSelected,
                    onClick = { onSelectCategory(id) },
                    modifier = Modifier.testTag("grid_cat_$id"),
                )
            }
        }
    }
}
