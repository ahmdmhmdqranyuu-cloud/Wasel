package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.R as CoreR
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.WaselAutoPromoCarousel
import com.aistudio.wasel.core.ui.components.WaselCircularCategoryStrip
import com.aistudio.wasel.core.ui.components.WaselReferenceLocationFilterRow
import com.aistudio.wasel.core.ui.components.WaselReferenceSearchBar
import com.aistudio.wasel.core.ui.components.WaselReferenceTopBar
import com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush
import com.aistudio.wasel.core.ui.components.waselRefCategoryHeading
import com.aistudio.wasel.core.ui.components.waselStoreMatchesRefCategory
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.R
import com.example.data.AccountingEngine
import com.example.data.Banner
import com.example.data.Category
import com.example.data.Product
import com.example.data.SavedAddress
import com.example.data.Store
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RemoteImageOrFallback
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber

@Composable
fun CustomerHomeScreen(
    brandName: String,
    selectedAddress: SavedAddress?,
    categories: List<Category>,
    banners: List<Banner>,
    stores: List<Store>,
    products: List<Product>,
    favoriteStoreIds: List<String>,
    cartCount: Int,
    unreadNotifs: Int,
    onOpenSearch: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCategories: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectStore: (Store) -> Unit,
    onSelectProduct: (Product, Store) -> Unit,
    onQuickAddToCart: (Product, Store) -> Unit,
    onOpenAccount: () -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onOpenAdmin: (() -> Unit)? = null,
    cartTotal: Double = 0.0,
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedRefCatId by remember { mutableStateOf<String?>(null) }
    var openOnly by remember { mutableStateOf(false) }
    var freeDeliveryOnly by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("DEFAULT") } // DEFAULT, RATING, FASTEST
    var showFilterDialog by remember { mutableStateOf(false) }

    val filterActive = openOnly || freeDeliveryOnly || sortMode != "DEFAULT"
    val locationLabel = selectedAddress?.label?.ifBlank { selectedAddress.details }
        ?: if (s.isRtl) "اختر موقع التوصيل" else s.selectAddress

    val shownStores = remember(stores, selectedRefCatId, searchQuery, openOnly, freeDeliveryOnly, sortMode) {
        var list = stores.filter { st ->
            waselStoreMatchesRefCategory(selectedRefCatId, st.categoryId, st.nameAr, st.descriptionAr)
        }
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            list = list.filter { st ->
                st.nameAr.contains(q, ignoreCase = true) ||
                    st.nameEn.contains(q, ignoreCase = true) ||
                    st.descriptionAr.contains(q, ignoreCase = true) ||
                    st.categoryId.contains(q, ignoreCase = true)
            }
        }
        if (openOnly) list = list.filter { it.openNow }
        if (freeDeliveryOnly) list = list.filter { it.deliveryFee <= 0.0 }
        when (sortMode) {
            "RATING" -> list.sortedByDescending { it.ratingAvg }
            "FASTEST" -> list.sortedBy { it.estimatedMinutes }
            else -> list
        }
    }

    val dealProducts = remember(products, selectedRefCatId, searchQuery, stores) {
        val allowedStoreIds = shownStores.map { it.id }.toSet()
        products.filter { it.available && it.storeId in allowedStoreIds }
            .sortedByDescending { it.discountPercent() }
            .take(10)
    }

    val sectionHeading = waselRefCategoryHeading(selectedRefCatId, s.isRtl)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartCount > 0) 96.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Top Row: Brand icon + name on Start (Right), Cart + Bell circular 3D buttons on End (Left)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WaselReferenceTopBar(
                        brandTitleEn = if (s.isRtl) "Wasel" else brandName.ifBlank { "Wasel" },
                        brandTitleAr = brandName.ifBlank { "واصل" },
                        cartCount = cartCount,
                        unreadNotifs = unreadNotifs,
                        onCartClick = onOpenCart,
                        onNotificationsClick = onOpenNotifications,
                    )

                    // 2. Second Row: Location picker on Start (Right) + "فلتر" pill on End (Left)
                    WaselReferenceLocationFilterRow(
                        locationLabel = locationLabel,
                        subtitle = if (s.isRtl) "التوصيل إلى" else s.deliverTo,
                        filterActive = filterActive,
                        filterLabel = if (s.isRtl) "فلتر" else "Filter",
                        onLocationClick = onOpenAccount,
                        onFilterClick = { showFilterDialog = true },
                    )

                    // 3. Third Row: Search bar pill with orange search icon + solid orange Mic button
                    WaselReferenceSearchBar(
                        query = searchQuery,
                        placeholder = if (s.isRtl) "ابحث عن مطعم، وجبة، أو منتج..." else s.searchHint,
                        onQueryChange = { searchQuery = it },
                        onSearch = { if (searchQuery.isBlank()) onOpenSearch() },
                        onClear = { searchQuery = "" },
                        onMicClick = onOpenSearch,
                    )
                }
            }

            // 4. Fourth Row: Horizontal circular category filter strip
            item {
                WaselCircularCategoryStrip(
                    selectedCategoryId = selectedRefCatId,
                    isRtl = s.isRtl,
                    onSelectCategory = { cat ->
                        selectedRefCatId = if (selectedRefCatId == cat.id) null else cat.id
                    },
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            // 5. Fifth Row: Auto-scrolling 3D Discount Carousel (advances automatically without dragging)
            item {
                WaselAutoPromoCarousel(
                    onSelectCategory = { catId ->
                        selectedRefCatId = if (selectedRefCatId == catId) null else catId
                    },
                )
            }

            // 6. Sixth Row: Section Heading + Dynamic Count + "عرض الكل"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = sectionHeading,
                            style = MaterialTheme.typography.titleLarge,
                            color = WaselBrandColors.Ink,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (s.isRtl) "${shownStores.size}+ متجر حولك" else "${shownStores.size} stores near you",
                            style = MaterialTheme.typography.labelMedium,
                            color = WaselBrandColors.Muted,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (onOpenAdmin != null) {
                            IconButton(
                                onClick = onOpenAdmin,
                                modifier = Modifier.testTag("home_admin_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = s.adminPortal,
                                    tint = WaselBrandColors.BrandOrange,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (selectedRefCatId != null || searchQuery.isNotBlank() || filterActive) {
                                        selectedRefCatId = null
                                        searchQuery = ""
                                        openOnly = false
                                        freeDeliveryOnly = false
                                        sortMode = "DEFAULT"
                                    } else {
                                        onOpenCategories()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("home_categories_view_all"),
                        ) {
                            Text(
                                text = if (s.isRtl) "عرض الكل" else "See all",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaselBrandColors.BrandOrange,
                                fontWeight = FontWeight.Bold,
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
            }

            // Empty state when no matching stores
            if (shownStores.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Storefront,
                        title = if (selectedRefCatId != null || searchQuery.isNotBlank() || filterActive) {
                            if (s.isRtl) "لا توجد متاجر مطابقة حالياً" else "No matching stores"
                        } else {
                            s.noStoresTitle
                        },
                        subtitle = if (selectedRefCatId != null || searchQuery.isNotBlank() || filterActive) {
                            if (s.isRtl) "جرّب قسمًا آخر أو اضغط عرض الكل لإظهار جميع المتاجر." else "Try another category or reset filters."
                        } else {
                            s.noStoresSubtitle
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                // Horizontal 3D Store Cards matching the reference screen exactly
                itemsIndexed(shownStores, key = { _, it -> "ref_${it.id}" }) { index, store ->
                    ReferenceStoreCard(
                        store = store,
                        index = index,
                        isFavorite = store.id in favoriteStoreIds,
                        onToggleFavorite = { onToggleFavoriteStore(store.id) },
                        onClick = { onSelectStore(store) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Deals / Highlights strip below stores
                if (dealProducts.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (s.isRtl) "أبرز المنتجات والوجبات" else s.todayDeals,
                            actionLabel = if (s.isRtl) "بحث" else s.navSearch,
                            onAction = onOpenSearch,
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(dealProducts, key = { it.id }) { product ->
                                val store = stores.firstOrNull { it.id == product.storeId }
                                if (store != null) {
                                    ProductMiniCard(
                                        product = product,
                                        onClick = { onSelectProduct(product, store) },
                                        onQuickAdd = { onQuickAddToCart(product, store) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating orange Cart Summary Bar matching the bottom of the reference image
        if (cartCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(18.dp),
                        spotColor = WaselBrandColors.BrandOrangeDeep.copy(alpha = 0.48f),
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFF8F2B), Color(0xFFFF5E00), Color(0xFFE04800)),
                        ),
                    )
                    .clickable(onClick = onOpenCart)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("home_floating_cart_bar"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WaselBrandColors.SurfaceHighlight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ShoppingCart,
                                    contentDescription = s.cart,
                                    tint = WaselBrandColors.BrandOrange,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF5200))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "$cartCount",
                                    color = Color(0xFFFFFBF4),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (s.isRtl) "عرض السلة" else "View Cart",
                                color = Color(0xFFFFFBF4),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = if (s.isRtl) {
                                    "$cartCount منتجات • ${AccountingEngine.formatMoney(cartTotal, true)}"
                                } else {
                                    "$cartCount items • ${AccountingEngine.formatMoney(cartTotal, false)}"
                                },
                                color = Color(0xFFFFFBF4).copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    Surface(
                        color = WaselBrandColors.SurfaceHighlight,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (s.isRtl) "إتمام الطلب" else "Checkout",
                                color = WaselBrandColors.BrandOrangeDeep,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = WaselBrandColors.BrandOrangeDeep,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter Dialog matching the "فلتر" pill button
    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = WaselBrandColors.Surface,
            title = {
                Text(
                    text = if (s.isRtl) "فلترة وترتيب المتاجر" else "Filter & Sort",
                    color = WaselBrandColors.Ink,
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = openOnly,
                            onClick = { openOnly = !openOnly },
                            label = { Text(if (s.isRtl) "مفتوح الآن" else "Open now") },
                        )
                        FilterChip(
                            selected = freeDeliveryOnly,
                            onClick = { freeDeliveryOnly = !freeDeliveryOnly },
                            label = { Text(if (s.isRtl) "توصيل مجاني" else "Free delivery") },
                        )
                    }
                    Text(
                        text = if (s.isRtl) "الترتيب حسب" else "Sort by",
                        style = MaterialTheme.typography.labelLarge,
                        color = WaselBrandColors.Muted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sortMode == "DEFAULT",
                            onClick = { sortMode = "DEFAULT" },
                            label = { Text(if (s.isRtl) "الأفضل" else "Default") },
                        )
                        FilterChip(
                            selected = sortMode == "RATING",
                            onClick = { sortMode = "RATING" },
                            label = { Text(if (s.isRtl) "الأعلى تقييماً" else "Top rated") },
                        )
                        FilterChip(
                            selected = sortMode == "FASTEST",
                            onClick = { sortMode = "FASTEST" },
                            label = { Text(if (s.isRtl) "الأسرع" else "Fastest") },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text(
                        text = if (s.isRtl) "تطبيق" else "Apply",
                        color = WaselBrandColors.BrandOrange,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        openOnly = false
                        freeDeliveryOnly = false
                        sortMode = "DEFAULT"
                        showFilterDialog = false
                    },
                ) {
                    Text(
                        text = if (s.isRtl) "إعادة ضبط" else "Reset",
                        color = WaselBrandColors.Muted,
                    )
                }
            },
        )
    }
}

@Composable
private fun ReferenceStoreCard(
    store: Store,
    index: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val fallbackRes = when {
        store.categoryId.contains("pizza", true) || store.nameAr.contains("بيتزا") -> CoreR.drawable.img_food_pizza
        store.categoryId.contains("burger", true) || store.nameAr.contains("برجر") -> CoreR.drawable.img_food_burger
        index % 3 == 0 -> CoreR.drawable.img_food_shawarma
        index % 3 == 1 -> CoreR.drawable.img_food_pizza
        else -> CoreR.drawable.img_food_burger
    }
    val promoBadgeText = when {
        !store.openNow -> if (s.isRtl) "مغلق الآن" else "Closed"
        index % 3 == 0 -> if (s.isRtl) "خصم 20%" else "20% OFF"
        index % 3 == 1 -> if (s.isRtl) "توصيل سريع" else "Fast"
        else -> if (s.isRtl) "خصم 15%" else "15% OFF"
    }
    val statusChipText = when {
        store.featured -> if (s.isRtl) "الأكثر طلباً" else "Popular"
        index % 2 == 0 -> if (s.isRtl) "الأكثر طلباً" else "Popular"
        else -> if (s.isRtl) "جديد" else "New"
    }
    val deliveryFeeText = if (store.deliveryFee <= 0.0) {
        if (s.isRtl) "توصيل مجاني" else "Free"
    } else {
        if (s.isRtl) "رسوم ${AccountingEngine.formatMoney(store.deliveryFee, true)}"
        else AccountingEngine.formatMoney(store.deliveryFee, false)
    }
    val etaText = "${(store.estimatedMinutes - 5).coerceAtLeast(10)}-${store.estimatedMinutes + 5} ${s.minutes}"

    Wasel3DCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(20.dp),
        elevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Start (Right in RTL): Rounded food thumbnail with Heart & Promo badge
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                RemoteImageOrFallback(
                    url = store.coverUrl,
                    fallbackResId = fallbackRes,
                    contentDescription = store.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                // Heart toggle at top-end corner of photo
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(WaselBrandColors.SurfaceHighlight.copy(alpha = 0.92f))
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = s.favorites,
                        tint = if (isFavorite) WaselBrandColors.BrandOrange else WaselBrandColors.Ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                // Warm beige discount / status pill at bottom-start of photo
                Surface(
                    color = if (store.openNow) WaselBrandColors.SurfaceHighlight else Color(0xFF4B3D33),
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = promoBadgeText,
                        color = if (store.openNow) WaselBrandColors.BrandOrangeDeep else Color(0xFFFFFBF4),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            // End (Left in RTL): Store Name + Verified + Rating + Tags + Meta Pills
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (s.isRtl) store.nameAr else store.nameEn.ifBlank { store.nameAr },
                        style = MaterialTheme.typography.titleMedium,
                        color = WaselBrandColors.Ink,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(17.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = WaselAmber,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (store.ratingCount > 0) {
                            "${String.format(java.util.Locale.US, "%.1f", store.ratingAvg)} (${store.ratingCount})"
                        } else {
                            if (s.isRtl) "4.8 (جديد)" else "4.8 (New)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = WaselBrandColors.Ink,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = store.descriptionAr.ifBlank {
                        if (s.isRtl) "توصيل سريع • جودة عالية" else "Fast delivery • Top quality"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Chips Row: Popular + Delivery Fee + ETA
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = WaselBrandColors.BrandPeach,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = WaselBrandColors.BrandOrangeDeep,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = statusChipText,
                                color = WaselBrandColors.BrandOrangeDeep,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        color = if (store.deliveryFee <= 0.0) Color(0xFFDFEFE1) else WaselBrandColors.SurfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeliveryDining,
                                contentDescription = null,
                                tint = if (store.deliveryFee <= 0.0) Color(0xFF1F7A3F) else WaselBrandColors.Ink,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = deliveryFeeText,
                                color = if (store.deliveryFee <= 0.0) Color(0xFF1F7A3F) else WaselBrandColors.Ink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = WaselBrandColors.Muted,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = etaText,
                        color = WaselBrandColors.Muted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = WaselBrandColors.Ink,
            fontWeight = FontWeight.ExtraBold,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = WaselBrandColors.BrandOrange, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StoreCard(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReferenceStoreCard(
        store = store,
        index = store.id.hashCode().let { if (it < 0) -it else it },
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun ProductMiniCard(
    product: Product,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
) {
    val s = LocalAppStrings.current
    val discount = product.discountPercent()
    Wasel3DCard(
        modifier = Modifier
            .width(164.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(108.dp)) {
                RemoteImageOrFallback(
                    url = product.imageUrls.firstOrNull().orEmpty(),
                    fallbackResId = R.drawable.img_hero_market,
                    contentDescription = product.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                if (discount > 0) {
                    StatusPill(
                        text = "-$discount%",
                        containerColor = WaselBrandColors.BrandOrange,
                        contentColor = Color(0xFFFFFBF4),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                    style = MaterialTheme.typography.titleSmall,
                    color = WaselBrandColors.Ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        AccountingEngine.formatMoney(product.price, s.isRtl),
                        style = MaterialTheme.typography.labelLarge,
                        color = WaselBrandColors.BrandOrangeDeep,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (discount > 0) {
                        Text(
                            AccountingEngine.formatMoney(product.originalPrice, s.isRtl),
                            style = MaterialTheme.typography.labelSmall,
                            color = WaselBrandColors.Muted,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
                Surface(
                    onClick = onQuickAdd,
                    shape = RoundedCornerShape(12.dp),
                    color = WaselBrandColors.BrandOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quick_add_${product.id}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = s.addToCart,
                            tint = Color(0xFFFFFBF4),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (s.isRtl) "أضف للسلة" else "Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFFBF4),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
