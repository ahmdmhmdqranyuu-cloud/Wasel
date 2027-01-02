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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import com.aistudio.wasel.core.R as CoreR
import com.aistudio.wasel.core.model.CategoryDto
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.WaselAutoPromoCarousel
import com.aistudio.wasel.core.ui.components.WaselCircularCategoryStrip
import com.aistudio.wasel.core.ui.components.WaselReferenceLocationFilterRow
import com.aistudio.wasel.core.ui.components.WaselReferenceSearchBar
import com.aistudio.wasel.core.ui.components.WaselReferenceTopBar
import com.aistudio.wasel.core.ui.components.waselRefCategoryHeading
import com.aistudio.wasel.core.ui.components.waselStoreMatchesRefCategory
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
    var freeDeliveryOnly by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("DEFAULT") } // DEFAULT, RATING, FASTEST
    var showFilterDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var selectedRefCatId by remember { mutableStateOf<String?>(state.selectedCategoryId) }

    val favContext = androidx.compose.ui.platform.LocalContext.current
    val favPrefs = remember(favContext) {
        favContext.getSharedPreferences("wasel_customer_prefs", android.content.Context.MODE_PRIVATE)
    }
    var selectedLocation by remember {
        mutableStateOf(
            favPrefs.getString("selected_location", null)
                ?.takeIf { it.isNotBlank() }
                ?: state.orders.firstOrNull()?.deliveryAddress?.takeIf { it.isNotBlank() }
                ?: "اختر موقع التوصيل",
        )
    }
    var customLocationDraft by remember { mutableStateOf(selectedLocation) }
    var favoriteIds by remember {
        mutableStateOf(favPrefs.getStringSet("favorite_store_ids", emptySet())?.toSet() ?: emptySet())
    }
    var recentSearches by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(favPrefs.getString("recent_searches", "[]") ?: "[]")
                List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }.take(6)
            }.getOrDefault(emptyList()),
        )
    }
    fun saveRecentSearch(raw: String) {
        val term = raw.trim()
        if (term.length < 2) return
        val updated = (listOf(term) + recentSearches.filterNot { it.equals(term, ignoreCase = true) }).take(6)
        recentSearches = updated
        favPrefs.edit().putString("recent_searches", JSONArray(updated).toString()).apply()
    }
    fun clearRecentSearches() {
        recentSearches = emptyList()
        favPrefs.edit().remove("recent_searches").apply()
    }
    fun saveLocation(loc: String) {
        val trimmed = loc.trim()
        if (trimmed.isNotEmpty()) {
            selectedLocation = trimmed
            favPrefs.edit().putString("selected_location", trimmed).apply()
        }
        showLocationDialog = false
    }

    val cartCount = state.cart.values.sumOf { it.qty }
    val cartTotal = state.cart.values.sumOf { it.product.price * it.qty }
    val unreadNotifs = state.notifications.count { !it.isRead }
    val filterActive = openOnly || freeDeliveryOnly || sortMode != "DEFAULT"

    val shownStores = remember(state.stores, openOnly, freeDeliveryOnly, sortMode, selectedRefCatId, search) {
        var list = state.stores.filter { st ->
            waselStoreMatchesRefCategory(selectedRefCatId, st.categoryId, st.nameAr, st.descriptionAr)
        }
        val q = search.trim()
        if (q.isNotEmpty()) {
            list = list.filter { st ->
                st.nameAr.contains(q, ignoreCase = true) ||
                    st.nameEn.contains(q, ignoreCase = true) ||
                    st.descriptionAr.contains(q, ignoreCase = true) ||
                    st.categoryId.contains(q, ignoreCase = true)
            }
        }
        if (openOnly) list = list.filter { it.isOpen }
        if (freeDeliveryOnly) list = list.filter { it.deliveryFee <= 0.0 }
        when (sortMode) {
            "RATING" -> list.sortedByDescending { it.ratingAvg }
            "FASTEST" -> list.sortedBy { it.estimatedMinutes }
            else -> list
        }
    }
    val searchSuggestions = remember(state.categories, state.stores, recentSearches, search) {
        val q = search.trim()
        if (q.isNotEmpty()) {
            (state.stores.map { it.nameAr } + state.categories.map { it.nameAr })
                .map { it.trim() }
                .filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .take(6)
        } else {
            emptyList()
        }
    }
    val activeOrder = state.orders.firstOrNull { it.status !in setOf("DELIVERED", "CANCELLED") }
    val sectionTitle = waselRefCategoryHeading(selectedRefCatId, isRtl = true)

    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            containerColor = WaselBrandColors.Surface,
            title = { Text("اختر موقع التوصيل", fontWeight = FontWeight.ExtraBold, color = WaselBrandColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customLocationDraft,
                        onValueChange = { customLocationDraft = it },
                        label = { Text("العنوان أو الحي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("location_input_field"),
                    )
                    val presets = listOf("وسط البلد", "الرياض، حي النرجس", "جدة، حي الشاطئ", "المنزل", "العمل")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { p ->
                            AssistChip(
                                onClick = { customLocationDraft = p },
                                label = { Text(p, maxLines = 1) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { saveLocation(customLocationDraft) }) {
                    Text("حفظ الموقع", fontWeight = FontWeight.Bold, color = WaselBrandColors.BrandOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text("إلغاء") }
            },
        )
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = WaselBrandColors.Surface,
            title = { Text("فلترة المتاجر والمنتجات", fontWeight = FontWeight.ExtraBold, color = WaselBrandColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = openOnly,
                            onClick = { openOnly = !openOnly },
                            label = { Text("مفتوح الآن") },
                        )
                        FilterChip(
                            selected = freeDeliveryOnly,
                            onClick = { freeDeliveryOnly = !freeDeliveryOnly },
                            label = { Text("توصيل مجاني") },
                        )
                    }
                    Text("ترتيب حسب:", style = MaterialTheme.typography.labelLarge, color = WaselBrandColors.Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(selected = sortMode == "DEFAULT", onClick = { sortMode = "DEFAULT" }, label = { Text("الافتراضي") })
                        FilterChip(selected = sortMode == "RATING", onClick = { sortMode = "RATING" }, label = { Text("الأعلى تقييماً") })
                        FilterChip(selected = sortMode == "FASTEST", onClick = { sortMode = "FASTEST" }, label = { Text("الأسرع") })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text("تطبيق", fontWeight = FontWeight.Bold, color = WaselBrandColors.BrandOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    openOnly = false
                    freeDeliveryOnly = false
                    sortMode = "DEFAULT"
                    showFilterDialog = false
                }) { Text("إعادة ضبط") }
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartCount > 0) 92.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // === EXACT REFERENCE TOP HEADER: App Logo (Right) + Cart & Bell (Left) ===
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WaselReferenceTopBar(
                        brandTitleEn = "Wasel",
                        brandTitleAr = "واصل",
                        cartCount = cartCount,
                        unreadNotifs = unreadNotifs,
                        onCartClick = onOpenCart,
                        onNotificationsClick = onOpenAccount,
                    )

                    // === SECOND ROW: Location Picker (Right) + Filter Pill (Left) ===
                    WaselReferenceLocationFilterRow(
                        locationLabel = selectedLocation,
                        subtitle = if (state.connectionState == BackendConnectionState.CONFIGURED_ONLINE) "التوصيل إلى • متصل" else "التوصيل إلى",
                        filterActive = filterActive,
                        filterLabel = if (filterActive) "فلتر نشط" else "فلتر",
                        onLocationClick = {
                            customLocationDraft = if (selectedLocation == "اختر موقع التوصيل") "" else selectedLocation
                            showLocationDialog = true
                        },
                        onFilterClick = { showFilterDialog = true },
                    )

                    // === THIRD ROW: 3D Beige Pill Search Bar with Orange Mic ===
                    WaselReferenceSearchBar(
                        query = search,
                        placeholder = "ابحث عن مطعم، وجبة، أو منتج...",
                        onQueryChange = {
                            search = it
                            onFilter(selectedRefCatId, it)
                        },
                        onSearch = {
                            saveRecentSearch(search)
                            onFilter(selectedRefCatId, search)
                        },
                        onClear = {
                            search = ""
                            onFilter(selectedRefCatId, "")
                        },
                        onMicClick = { saveRecentSearch(search) },
                    )

                    // Live Search Suggestions (only when typing or recent history exists)
                    if (search.isNotBlank() && searchSuggestions.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(searchSuggestions, key = { "home_suggest_$it" }) { term ->
                                AssistChip(
                                    onClick = {
                                        search = term
                                        saveRecentSearch(term)
                                        onFilter(selectedRefCatId, term)
                                    },
                                    label = { Text(term, maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = WaselBrandColors.BrandOrange,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_suggestion_chip"),
                                )
                            }
                        }
                    } else if (search.isBlank() && recentSearches.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(recentSearches, key = { "home_recent_$it" }) { term ->
                                AssistChip(
                                    onClick = {
                                        search = term
                                        onFilter(selectedRefCatId, term)
                                    },
                                    label = { Text(term, maxLines = 1) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                            item(key = "home_clear_recent") {
                                AssistChip(
                                    onClick = { clearRecentSearches() },
                                    label = { Text("مسح", color = WaselBrandColors.BrandOrange) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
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

            // === FOURTH ROW: Circular Pastel Category Filter Strip (side by side) ===
            item {
                WaselCircularCategoryStrip(
                    selectedCategoryId = selectedRefCatId,
                    isRtl = true,
                    onSelectCategory = { cat ->
                        val nextCat = if (selectedRefCatId.equals(cat.id, ignoreCase = true)) null else cat.id
                        selectedRefCatId = nextCat
                        onFilter(nextCat, search)
                    },
                )
            }

            // === FIFTH ROW: Auto-Scrolling Discounts Carousel (يتحرك دون تمرير) ===
            item {
                WaselAutoPromoCarousel(
                    onSelectCategory = { catId ->
                        selectedRefCatId = catId
                        onFilter(catId, search)
                    },
                )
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

            // === SECTION HEADER: Dynamic per selected circular category ===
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
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = WaselBrandColors.Ink,
                        )
                        Text(
                            text = "${shownStores.size}+ متجر حولك",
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
                            val updated = if (store.id in favoriteIds) favoriteIds - store.id else favoriteIds + store.id
                            favoriteIds = updated
                            favPrefs.edit().putStringSet("favorite_store_ids", updated).apply()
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
                                color = WaselBrandColors.SurfaceHighlight,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 3.dp,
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
                                Text("$cartCount", color = Color(0xFFFFFBF4), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column {
                            Text(
                                text = "عرض السلة",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFFBF4),
                            )
                            Text(
                                text = "$cartCount منتجات • ${GeoUtils.formatCurrency(cartTotal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFFBF4).copy(alpha = 0.92f),
                            )
                        }
                    }

                    Surface(
                        color = WaselBrandColors.SurfaceHighlight,
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 3.dp,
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

    Wasel3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(20.dp),
        elevation = 6.dp,
        onClick = onClick,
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
                    color = WaselBrandColors.SurfaceHighlight.copy(alpha = 0.94f),
                    shadowElevation = 3.dp,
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
                // Bottom pill badge matching reference ("خصم 20%" / "توصيل سريع" / "خصم 15%")
                val badgeText = when {
                    !store.isOpen -> "مغلق"
                    index % 3 == 0 -> "خصم 20%"
                    index % 3 == 1 -> "توصيل سريع"
                    else -> "خصم 15%"
                }
                Surface(
                    color = if (store.isOpen) WaselBrandColors.SurfaceHighlight.copy(alpha = 0.96f) else Color(0xFFFEECEC),
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!store.isOpen) WaselBrandColors.Danger else WaselBrandColors.BrandOrangeDeep,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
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
                    Surface(color = WaselBrandColors.SurfaceVariant, shape = RoundedCornerShape(8.dp), border = BorderStroke(0.75.dp, WaselBrandColors.Border)) {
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
            .background(com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush),
    ) {
        com.aistudio.wasel.core.ui.components.WaselGradientHeaderBar(
            title = "واصل - تطبيق العميل",
            icon = Icons.Rounded.ShoppingBag,
            applyStatusBarsPadding = true,
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(3) }) {
                com.aistudio.wasel.core.ui.components.WaselSectionTitle(
                    title = "الأقسام التجارية",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
            items(mergedCategories, key = { it.first }) { (id, nameAr, iconKey) ->
                val isSelected = selectedCategoryId == id
                com.aistudio.wasel.core.ui.components.GlossyOrangeCategoryCard(
                    label = nameAr,
                    icon = com.aistudio.wasel.core.ui.components.waselCategoryIconFor(iconKey),
                    imageRes = com.aistudio.wasel.core.ui.components.waselCategoryDrawableRes(iconKey),
                    compact = false,
                    selected = isSelected,
                    onClick = { onSelectCategory(id) },
                    modifier = Modifier.testTag("grid_cat_$id"),
                )
            }
        }
    }
}
