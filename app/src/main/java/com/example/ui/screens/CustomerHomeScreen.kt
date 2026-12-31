package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountingEngine
import com.example.data.Banner
import com.example.data.Category
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.Product
import com.example.data.SavedAddress
import com.example.data.Store
import com.example.ui.components.DrawableBannerImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RemoteImageOrFallback
import com.example.ui.components.StatusPill
import com.aistudio.wasel.core.ui.components.GlossyOrangeIcon
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.ui.components.categoryIconForKey
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselEmerald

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
) {
    val s = LocalAppStrings.current
    val effectiveCategories = categories.filter { it.active }.ifEmpty {
        DEFAULT_CATEGORIES.take(12).mapIndexed { idx, seed ->
            Category(id = seed.slug, nameAr = seed.nameAr, nameEn = seed.nameEn, iconKey = seed.iconKey, sortOrder = idx.toLong())
        }
    }
    val featuredStores = stores.filter { it.featured }.ifEmpty { stores.take(5) }
    val dealProducts = products.filter { it.discountPercent() > 0 }.take(10)
    val bestsellers = products.filter { it.bestseller }.ifEmpty { products.take(10) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WaselBrandColors.Background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Brand & Address Header (clean white card matching reference mockup)
        item {
            Surface(
                color = Color.White,
                shadowElevation = 1.dp,
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f).clickable(onClick = onOpenAccount),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = "$brandName · ${s.deliverTo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaselBrandColors.BrandOrange,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = selectedAddress?.label?.ifBlank { selectedAddress.details } ?: s.selectAddress,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button"),
                        ) {
                            BadgedBox(badge = {
                                if (unreadNotifs > 0) Badge { Text("$unreadNotifs") }
                            }) {
                                Icon(Icons.Rounded.Notifications, contentDescription = s.notifications)
                            }
                        }
                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier.testTag("home_cart_button"),
                        ) {
                            BadgedBox(badge = {
                                if (cartCount > 0) Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("$cartCount") }
                            }) {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = s.cart)
                            }
                        }
                        IconButton(
                            onClick = onOpenAccount,
                            modifier = Modifier.testTag("home_account_button"),
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = s.navAccount)
                        }
                        if (onOpenAdmin != null) {
                            IconButton(
                                onClick = onOpenAdmin,
                                modifier = Modifier.testTag("home_admin_button"),
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = s.adminPortal, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                // Universal Search Trigger Bar (matching Wassally orange pill)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar"),
                    color = Color(0xFFF6F6F8),
                    shape = RoundedCornerShape(999.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFECECEE)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = s.navSearch, tint = WaselBrandColors.BrandOrange)
                            Text(
                                text = s.searchHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WaselBrandColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WaselBrandColors.BrandOrange),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            }
        }

        // Hero Promotional Carousel
        item {
            val heroSlides = if (banners.any { it.active }) {
                banners.filter { it.active }.mapIndexed { i, b ->
                    Triple(
                        if (s.isRtl) b.titleAr else b.titleEn.ifBlank { b.titleAr },
                        if (s.isRtl) b.subtitleAr else b.subtitleEn.ifBlank { b.subtitleAr },
                        when (i % 3) {
                            0 -> R.drawable.img_hero_food
                            1 -> R.drawable.img_hero_market
                            else -> R.drawable.img_hero_fashion
                        }
                    )
                }
            } else {
                listOf(
                    Triple(
                        if (s.isRtl) "عرض خاص • خصم 30%" else "Special Offer • 30% Off",
                        if (s.isRtl) "على طلبك الأول من أشهى المطاعم" else "On your first order from top restaurants",
                        com.aistudio.wasel.core.R.drawable.img_promo_burger,
                    ),
                    Triple(
                        if (s.isRtl) "السوبر ماركت والخضار الطازجة" else "Fresh groceries in minutes",
                        if (s.isRtl) "كل احتياجات البيت بضغطة زر" else "Everyday essentials to your door",
                        R.drawable.img_hero_market,
                    ),
                    Triple(
                        if (s.isRtl) "الأزياء، العطور والإلكترونيات" else "Fashion, beauty & tech",
                        if (s.isRtl) "متاجر موثقة ودفع عند الاستلام" else "Verified stores · Cash on Delivery",
                        R.drawable.img_hero_fashion,
                    ),
                )
            }
            val pagerState = rememberPagerState(pageCount = { heroSlides.size })
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
            ) { page ->
                val (title, sub, drawableRes) = heroSlides[page]
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth().height(168.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DrawableBannerImage(
                            resId = drawableRes,
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            WaselBrandColors.BrandOrangeDeep.copy(alpha = 0.86f),
                                            WaselBrandColors.BrandOrange.copy(alpha = 0.32f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 2,
                            )
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Categories Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = s.allCategories,
                    actionLabel = if (s.isRtl) "عرض الكل" else "See all",
                    onAction = onOpenCategories,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(effectiveCategories, key = { it.id }) { cat ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(78.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectCategory(cat.id) }
                                .padding(vertical = 4.dp),
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(18.dp),
                                shadowElevation = 1.5.dp,
                                border = androidx.compose.foundation.BorderStroke(0.75.dp, Color(0xFFECECEE)),
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    GlossyOrangeIcon(
                                        icon = categoryIconForKey(cat.iconKey + " " + cat.nameAr),
                                        contentDescription = cat.nameAr,
                                        size = 34.dp,
                                    )
                                }
                            }
                            Text(
                                text = if (s.isRtl) cat.nameAr else cat.nameEn.ifBlank { cat.nameAr },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = WaselBrandColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Empty guidance when no approved stores yet
        if (stores.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Storefront,
                    title = s.noStoresTitle,
                    subtitle = s.noStoresSubtitle,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            // Featured Stores Horizontal Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = s.featuredStores)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(featuredStores, key = { it.id }) { store ->
                            StoreCard(
                                store = store,
                                isFavorite = store.id in favoriteStoreIds,
                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                onClick = { onSelectStore(store) },
                                modifier = Modifier.width(276.dp),
                            )
                        }
                    }
                }
            }

            // Deals & Bestsellers
            val highlightProducts = dealProducts.ifEmpty { bestsellers }
            if (highlightProducts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = if (dealProducts.isNotEmpty()) s.todayDeals else s.bestsellers)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(highlightProducts, key = { it.id }) { product ->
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

            // Nearby Open Stores
            item {
                SectionHeader(title = s.nearbyStores)
            }
            items(stores, key = { "list_${it.id}" }) { store ->
                StoreCard(
                    store = store,
                    isFavorite = store.id in favoriteStoreIds,
                    onToggleFavorite = { onToggleFavoriteStore(store.id) },
                    onClick = { onSelectStore(store) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Browse All Products with 1-tap Add to Cart
            val availableProducts = products.filter { it.available }
            if (availableProducts.isNotEmpty()) {
                item {
                    SectionHeader(title = if (s.isRtl) "تصفح المنتجات وأضف للسلة" else "Browse Products")
                }
                items(availableProducts, key = { "home_prod_${it.id}" }) { product ->
                    val store = stores.firstOrNull { it.id == product.storeId }
                    if (store != null) {
                        HomeProductBrowseRow(
                            product = product,
                            storeName = if (s.isRtl) store.nameAr else store.nameEn.ifBlank { store.nameAr },
                            onClick = { onSelectProduct(product, store) },
                            onQuickAdd = { onQuickAddToCart(product, store) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.primary)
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
    val s = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(128.dp)) {
                RemoteImageOrFallback(
                    url = store.coverUrl,
                    fallbackResId = R.drawable.img_hero_food,
                    contentDescription = store.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    StatusPill(
                        text = if (store.openNow) s.openNow else s.closed,
                        containerColor = if (store.openNow) WaselEmerald else Color(0xFF4B5563),
                        contentColor = Color.White,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.85f), CircleShape),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = s.favorites,
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color(0xFF374151),
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (s.isRtl) store.nameAr else store.nameEn.ifBlank { store.nameAr },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = WaselAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (store.ratingCount > 0) String.format(java.util.Locale.US, "%.1f", store.ratingAvg) else (if (s.isRtl) "جديد" else "New"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${store.estimatedMinutes} ${s.minutes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            AccountingEngine.formatMoney(store.deliveryFee, s.isRtl),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (store.minOrder > 0) {
                        Text(
                            "${s.minOrder} ${AccountingEngine.formatMoney(store.minOrder, s.isRtl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductMiniCard(
    product: Product,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
) {
    val s = LocalAppStrings.current
    val discount = product.discountPercent()
    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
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
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        AccountingEngine.formatMoney(product.price, s.isRtl),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (discount > 0) {
                        Text(
                            AccountingEngine.formatMoney(product.originalPrice, s.isRtl),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
                Surface(
                    onClick = onQuickAdd,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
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
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (s.isRtl) "أضف للسلة" else "Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeProductBrowseRow(
    product: Product,
    storeName: String,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val discount = product.discountPercent()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_product_row_${product.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                RemoteImageOrFallback(
                    url = product.imageUrls.firstOrNull().orEmpty(),
                    fallbackResId = R.drawable.img_hero_food,
                    contentDescription = product.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                if (discount > 0) {
                    StatusPill(
                        text = "-$discount%",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = AccountingEngine.formatMoney(product.price, s.isRtl),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (discount > 0) {
                        Text(
                            text = AccountingEngine.formatMoney(product.originalPrice, s.isRtl),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
            }
            IconButton(
                onClick = onQuickAdd,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("browse_quick_add_${product.id}"),
            ) {
                Icon(
                    Icons.Rounded.AddShoppingCart,
                    contentDescription = s.addToCart,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

