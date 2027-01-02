package com.aistudio.wasel.customer

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.OrderTrackingResponse
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.LiveTrackingMapCard
import com.aistudio.wasel.core.ui.components.OrderTimeline
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.Wasel3DIconBadge
import com.aistudio.wasel.core.ui.components.Wasel3DStatTile
import com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush
import com.aistudio.wasel.core.ui.components.wasel3DCard
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.util.GeoUtils
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay

@Composable
fun CustomerHomeTab(
    state: CustomerUiState,
    onFilter: (String?, String) -> Unit,
    onOpenStore: (StoreDto) -> Unit,
    onBackFromStore: () -> Unit,
    onAddToCart: (StoreDto, com.aistudio.wasel.core.model.ProductDto) -> Unit,
    onChangeCartQty: (String, Int) -> Unit = { _, _ -> },
    onOpenCart: () -> Unit = {},
    onTrackActiveOrder: (String) -> Unit = {},
) {
    val activeStore = state.activeStore
    if (activeStore != null) {
        BackHandler { onBackFromStore() }
        var prodQuery by remember(activeStore.id) { mutableStateOf("") }
        val shownProducts = remember(state.storeProducts, prodQuery) {
            val q = prodQuery.trim()
            if (q.isEmpty()) state.storeProducts
            else state.storeProducts.filter {
                it.nameAr.contains(q, ignoreCase = true) || it.descriptionAr.contains(q, ignoreCase = true)
            }
        }
        val cartForStore = state.cartStore?.id == activeStore.id && state.cart.isNotEmpty()
        val storeCartCount = if (cartForStore) state.cart.values.sumOf { it.qty } else 0
        val storeCartTotal = if (cartForStore) state.cart.values.sumOf { it.product.price * it.qty } else 0.0

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onBackFromStore,
                            modifier = Modifier.testTag("customer_back_to_stores"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع للمتاجر")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeStore.nameAr, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${activeStore.address} • ${activeStore.openHours}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(if (activeStore.isOpen) "APPROVED" else "SUSPENDED")
                    }
                }
                item {
                    OutlinedTextField(
                        value = prodQuery,
                        onValueChange = { prodQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث في المنتجات") },
                        placeholder = { Text("ابحث داخل ${activeStore.nameAr}...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_product_search_input"),
                    )
                }
                if (shownProducts.isEmpty() && !state.isLoading) {
                    item {
                        EmptyStateCard(
                            title = "لا توجد منتجات مطابقة",
                            subtitle = "سيعرض المتجر منتجاته فور إضافتها من تطبيق التاجر.",
                            icon = Icons.Rounded.ShoppingBag,
                        )
                    }
                } else {
                    items(shownProducts, key = { it.id }) { prod ->
                        val qtyInCart = if (state.cartStore?.id == activeStore.id) state.cart[prod.id]?.qty ?: 0 else 0
                        val discountPct = if (prod.originalPrice > prod.price && prod.originalPrice > 0) {
                            (((prod.originalPrice - prod.price) / prod.originalPrice) * 100.0).toInt()
                        } else 0

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (prod.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = prod.imageUrl,
                                        contentDescription = prod.nameAr,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(prod.nameAr, style = MaterialTheme.typography.titleMedium)
                                        if (discountPct > 0) {
                                            Surface(color = Color(0xFFFFEDE6), shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    "-$discountPct%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (prod.descriptionAr.isNotBlank()) {
                                        Text(
                                            prod.descriptionAr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            GeoUtils.formatCurrency(prod.price),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (prod.originalPrice > prod.price) {
                                            Text(
                                                GeoUtils.formatCurrency(prod.originalPrice),
                                                style = MaterialTheme.typography.labelMedium.copy(textDecoration = TextDecoration.LineThrough),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                if (qtyInCart > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onChangeCartQty(prod.id, -1) }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص")
                                        }
                                        Text("$qtyInCart", style = MaterialTheme.typography.titleMedium)
                                        IconButton(onClick = { onAddToCart(activeStore, prod) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "زيادة")
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onAddToCart(activeStore, prod) },
                                        enabled = activeStore.isOpen,
                                        modifier = Modifier.testTag("add_product_${prod.id}"),
                                    ) {
                                        Text(if (activeStore.isOpen) "أضف" else "مغلق")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (cartForStore) {
                Surface(
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCart() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("view_store_cart_bar"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = "السلة", tint = Color.White)
                            Text(
                                "عرض السلة ($storeCartCount)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                        }
                        Text(
                            GeoUtils.formatCurrency(storeCartTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
        return
    }

    var search by remember { mutableStateOf(state.searchQuery) }
    var openOnly by remember { mutableStateOf(false) }
    val shownStores = remember(state.stores, openOnly) {
        if (openOnly) state.stores.filter { it.isOpen } else state.stores
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFE1481F), Color(0xFFFF7A45)),
                            ),
                        )
                        .padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "أهلاً ${state.user?.name?.split(" ")?.firstOrNull().orEmpty()}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "اطلب من أقرب المطاعم والمتاجر وتابع مندوبك لحظة بلحظة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }
        val activeOrder = state.orders.firstOrNull { it.status !in setOf("DELIVERED", "CANCELLED") }
        if (activeOrder != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTrackActiveOrder(activeOrder.id) }
                        .testTag("home_active_order_banner"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "طلبك النشط من ${activeOrder.storeName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${GeoUtils.statusLabelAr(activeOrder.status)} • اضغط للتتبع الحي",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(activeOrder.status)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it
                    onFilter(state.selectedCategoryId, it)
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                placeholder = { Text("ابحث عن مطعم أو متجر...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_search_input"),
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.selectedCategoryId == null,
                    onClick = { onFilter(null, search) },
                    label = { Text("الكل") },
                    modifier = Modifier.testTag("cat_all"),
                )
                FilterChip(
                    selected = openOnly,
                    onClick = { openOnly = !openOnly },
                    label = { Text("مفتوح الآن") },
                    modifier = Modifier.testTag("filter_open_only"),
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategoryId == cat.id,
                        onClick = { onFilter(cat.id, search) },
                        label = { Text(cat.nameAr) },
                        modifier = Modifier.testTag("cat_${cat.id}"),
                    )
                }
            }
        }
        if (shownStores.isEmpty() && !state.isLoading) {
            item {
                EmptyStateCard(
                    title = "لا توجد متاجر مطابقة",
                    subtitle = "بمجرد اعتماد المتاجر من الإدارة ستظهر هنا فوراً.",
                    icon = Icons.Rounded.Storefront,
                )
            }
        } else {
            items(shownStores, key = { it.id }) { store ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStore(store) }
                        .testTag("store_card_${store.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (store.coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = store.coverUrl,
                                contentDescription = store.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(store.nameAr, style = MaterialTheme.typography.titleMedium)
                                if (store.featured == 1) {
                                    Surface(color = Color(0xFFFFF4E5), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "مميز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = "التقييم",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(String.format("%.1f", store.ratingAvg), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Text(
                            store.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("التوصيل: ${GeoUtils.formatCurrency(store.deliveryFee)}", style = MaterialTheme.typography.labelMedium)
                            Text("الوقت: ~${store.estimatedMinutes} د", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = if (store.isOpen) "مفتوح الآن" else "مغلق",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (store.isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun CustomerCartTab(
    state: CustomerUiState,
    onChangeQty: (String, Int) -> Unit,
    onPlaceOrder: (String, String, String, String, Double, Double) -> Unit,
    onClearCart: () -> Unit = {},
    onAddToCart: (StoreDto, ProductDto) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(state.user?.phone.orEmpty()) }
    var coupon by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var lat by remember { mutableDoubleStateOf(0.0) }
    var lng by remember { mutableDoubleStateOf(0.0) }
    var gpsStatus by remember { mutableStateOf("") }

    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        lat = loc.latitude
                        lng = loc.longitude
                        gpsStatus = "تم تحديد الموقع: %.4f, %.4f".format(lat, lng)
                    } else {
                        gpsStatus = "تعذر قراءة موقع GPS حالياً."
                    }
                }
        } else {
            gpsStatus = "تم رفض إذن الموقع."
        }
    }

    val entries = state.cart.values.toList()
    if (entries.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyStateCard(
                title = "سلة التسوق فارغة",
                subtitle = "اختر متجراً وأضف المنتجات التي تريدها لإتمام الطلب.",
                icon = Icons.Rounded.ShoppingBag,
            )
        }
        return
    }

    val subtotal = entries.sumOf { it.product.price * it.qty }
    val deliveryFee = state.cartStore?.deliveryFee ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "السلة — ${state.cartStore?.nameAr.orEmpty()}",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(
                    onClick = onClearCart,
                    modifier = Modifier.testTag("clear_cart_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "تفريغ السلة")
                    Text(" تفريغ")
                }
            }
        }
        items(entries, key = { it.product.id }) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.product.nameAr, style = MaterialTheme.typography.titleMedium)
                        Text(GeoUtils.formatCurrency(entry.product.price * entry.qty), style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeQty(entry.product.id, -1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الكمية")
                        }
                        Text("${entry.qty}", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onChangeQty(entry.product.id, 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "زيادة الكمية")
                        }
                    }
                }
            }
        }
        val cartStore = state.cartStore
        val upsellProducts = if (cartStore != null) {
            state.storeProducts.filter {
                it.isAvailable && it.storeId == cartStore.id && it.id !in state.cart.keys
            }.take(8)
        } else {
            emptyList()
        }
        if (cartStore != null && upsellProducts.isNotEmpty()) {
            item(key = "cart_upsell_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "قد يعجبك أيضاً من نفس المتجر",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(upsellProducts, key = { "upsell_${it.id}" }) { prod ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.width(156.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (prod.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = prod.imageUrl,
                                                contentDescription = prod.nameAr,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.ShoppingBag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = prod.nameAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = GeoUtils.formatCurrency(prod.price),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    OutlinedButton(
                                        onClick = { onAddToCart(cartStore, prod) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("cart_suggest_add_${prod.id}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "إضافة ${prod.nameAr}",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(" أضف")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("عنوان التوصيل بالتفصيل") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_input"),
            )
        }
        item {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف للتواصل") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = coupon,
                onValueChange = { coupon = it },
                label = { Text("كود الخصم (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات للمتجر أو المندوب") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedButton(
                onClick = {
                    locLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attach_gps_button"),
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "تحديد الموقع")
                Text("  إرفاق موقعي الحالي (GPS)")
            }
            if (gpsStatus.isNotBlank()) {
                Text(gpsStatus, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("المجموع الفرعي: ${GeoUtils.formatCurrency(subtotal)}")
                    Text("رسوم التوصيل (تُحسب نهائياً على السيرفر): ${GeoUtils.formatCurrency(deliveryFee)}")
                    Text(
                        "الإجمالي المبدئي: ${GeoUtils.formatCurrency(subtotal + deliveryFee)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item {
            Button(
                onClick = { onPlaceOrder(address, phone, coupon, notes, lat, lng) },
                enabled = !state.isLoading,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("place_order_button"),
            ) {
                Text("تأكيد وإرسال الطلب")
            }
        }
    }
}

@Composable
fun CustomerOrdersTab(
    orders: List<OrderDto>,
    tracking: OrderTrackingResponse?,
    onTrackOrder: (String) -> Unit,
    onCloseTracking: () -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitReview: (String, Int, String) -> Unit,
) {
    var reviewOrderId by remember { mutableStateOf<String?>(null) }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    var showCancelDialog by remember { mutableStateOf(false) }

    if (tracking != null) {
        val context = LocalContext.current
        val orderItems = remember(tracking.order.itemsJson) { SalesAnalyticsEngine.parseOrderItems(tracking.order.itemsJson) }
        BackHandler { onCloseTracking() }
        LaunchedEffect(tracking.order.id, tracking.order.status) {
            if (tracking.order.status !in setOf("DELIVERED", "CANCELLED")) {
                while (true) {
                    delay(8000)
                    onTrackOrder(tracking.order.id)
                }
            }
        }
        if (showCancelDialog) {
            AlertDialog(
                onDismissRequest = { showCancelDialog = false },
                title = { Text("إلغاء الطلب #${tracking.order.id}؟") },
                text = { Text("يمكن إلغاء الطلب مجاناً قبل قبول المتجر.") },
                confirmButton = {
                    Button(
                        onClick = {
                            onCancelOrder(tracking.order.id)
                            showCancelDialog = false
                        },
                        modifier = Modifier.testTag("confirm_cancel_order_button"),
                    ) { Text("تأكيد الإلغاء") }
                },
                dismissButton = {
                    TextButton(onClick = { showCancelDialog = false }) { Text("تراجع") }
                },
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCloseTracking) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Text("تتبع #${tracking.order.id}", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onTrackOrder(tracking.order.id) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث التتبع")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(tracking.order.status)
                    if (tracking.order.prepMinutes > 0 && tracking.order.status in setOf("ACCEPTED", "PREPARING")) {
                        Text(
                            "التجهيز: ~${tracking.order.prepMinutes} د",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                LiveTrackingMapCard(
                    storeLat = tracking.order.storeLat,
                    storeLng = tracking.order.storeLng,
                    customerLat = tracking.order.customerLat,
                    customerLng = tracking.order.customerLng,
                    driverLat = tracking.order.driverLat,
                    driverLng = tracking.order.driverLng,
                    storeLabel = tracking.order.storeName,
                    customerLabel = tracking.order.deliveryAddress,
                )
            }
            if (tracking.order.driverName.isNotBlank()) {
                item {
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المندوب: ${tracking.order.driverName}", style = MaterialTheme.typography.titleMedium)
                                if (tracking.order.driverPhone.isNotBlank()) {
                                    Text("الهاتف: ${tracking.order.driverPhone}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (tracking.order.driverPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { GeoUtils.openDialer(context, tracking.order.driverPhone) },
                                    modifier = Modifier.testTag("call_driver_button"),
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "اتصال بالمندوب", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
            if (orderItems.isNotEmpty()) {
                item {
                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("تفاصيل الأصناف", style = MaterialTheme.typography.labelLarge)
                            orderItems.forEach { entry ->
                                Text(
                                    "${entry.qty}× ${entry.name} — ${GeoUtils.formatCurrency(entry.unitPrice * entry.qty)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "الإجمالي: ${GeoUtils.formatCurrency(tracking.order.total)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            item {
                Text("سجل مراحل الطلب", style = MaterialTheme.typography.titleMedium)
                OrderTimeline(tracking.history)
            }
            if (tracking.order.status == "PENDING") {
                item {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cancel_order_button"),
                    ) {
                        Text("إلغاء الطلب")
                    }
                }
            }
        }
        return
    }

    if (reviewOrderId != null) {
        AlertDialog(
            onDismissRequest = { reviewOrderId = null },
            title = { Text("قيّم تجربتك") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s ->
                            FilterChip(
                                selected = rating == s,
                                onClick = { rating = s },
                                label = { Text("$s ★") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("تعليق اختياري") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(reviewOrderId!!, rating, comment)
                    reviewOrderId = null
                    comment = ""
                }) { Text("إرسال التقييم") }
            },
            dismissButton = {
                TextButton(onClick = { reviewOrderId = null }) { Text("إلغاء") }
            },
        )
    }

    var orderFilter by remember { mutableIntStateOf(0) } // 0 Active, 1 Past
    val displayedOrders = remember(orders, orderFilter) {
        if (orderFilter == 0) orders.filter { it.status !in setOf("DELIVERED", "CANCELLED") }
        else orders.filter { it.status in setOf("DELIVERED", "CANCELLED") }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = orderFilter == 0,
                    onClick = { orderFilter = 0 },
                    label = { Text("النشطة (${orders.count { it.status !in setOf("DELIVERED", "CANCELLED") }})") },
                    modifier = Modifier.testTag("customer_orders_active_filter"),
                )
                FilterChip(
                    selected = orderFilter == 1,
                    onClick = { orderFilter = 1 },
                    label = { Text("السابقة (${orders.count { it.status in setOf("DELIVERED", "CANCELLED") }})") },
                    modifier = Modifier.testTag("customer_orders_past_filter"),
                )
            }
        }
        if (displayedOrders.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (orderFilter == 0) "لا توجد طلبات نشطة حالياً" else "لا توجد طلبات سابقة",
                    subtitle = "ستظهر جميع طلباتك النشطة والسابقة هنا.",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                )
            }
        } else {
            items(displayedOrders, key = { it.id }) { order ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(order.storeName, style = MaterialTheme.typography.titleMedium)
                            StatusPill(order.status)
                        }
                        Text("الإجمالي: ${GeoUtils.formatCurrency(order.total)}", style = MaterialTheme.typography.bodyMedium)
                        Text(order.deliveryAddress, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onTrackOrder(order.id) },
                                modifier = Modifier.testTag("track_order_${order.id}"),
                            ) { Text("تتبع الطلب") }
                            if (order.status == "DELIVERED") {
                                OutlinedButton(onClick = { reviewOrderId = order.id }) {
                                    Text("تقييم")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerAccountTab(
    state: CustomerUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onMarkNotificationRead: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val favCount = remember(context) {
        context.getSharedPreferences("wasel_customer_prefs", android.content.Context.MODE_PRIVATE)
            .getStringSet("favorite_store_ids", emptySet())?.size ?: 0
    }
    val totalOrders = state.orders.size
    val activeOrders = state.orders.count { it.status !in setOf("DELIVERED", "CANCELLED", "REJECTED") }
    val completedOrders = state.orders.count { it.status == "DELIVERED" }
    val totalSpent = state.orders
        .filter { it.status !in setOf("CANCELLED", "REJECTED") }
        .sumOf { it.total }
    val avgOrder = if (totalOrders > 0) totalSpent / totalOrders else 0.0
    val displayName = state.user?.name.orEmpty().ifBlank { "عميل واصل" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush)
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 3D Customer Profile Header
        item {
            Wasel3DCard(
                shape = RoundedCornerShape(22.dp),
                elevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .wasel3DCard(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    elevation = 5.dp,
                                    topColor = Color(0xFFFF962E),
                                    bottomColor = WaselBrandColors.BrandOrangeDeep,
                                    borderTop = Color.White.copy(alpha = 0.7f),
                                    borderBottom = Color(0xFF9C3200),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = displayName.firstOrNull()?.toString() ?: "ع",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFFFFBF4),
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = WaselBrandColors.Ink,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!state.user?.email.isNullOrBlank()) {
                                Text(
                                    state.user?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WaselBrandColors.Muted,
                                )
                            }
                            if (!state.user?.phone.isNullOrBlank()) {
                                Text(
                                    state.user?.phone.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WaselBrandColors.BrandOrangeDeep,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Surface(
                            color = WaselBrandColors.BrandPeach,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "حساب عميل",
                                style = MaterialTheme.typography.labelSmall,
                                color = WaselBrandColors.BrandOrangeDeep,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3D Customer KPIs Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "إجمالي الطلبات",
                    value = "$totalOrders",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    accentColor = WaselBrandColors.BrandOrange,
                    subtitle = "$completedOrders مكتمل",
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "طلبات نشطة",
                    value = "$activeOrders",
                    icon = Icons.Rounded.LocalShipping,
                    accentColor = WaselBrandColors.Teal,
                    subtitle = "قيد المتابعة",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "إجمالي الإنفاق",
                    value = GeoUtils.formatCurrency(totalSpent),
                    icon = Icons.Rounded.Payments,
                    accentColor = WaselBrandColors.Success,
                    subtitle = if (totalOrders > 0) "متوسط ${GeoUtils.formatCurrency(avgOrder)}" else null,
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "المتاجر المفضلة",
                    value = "$favCount",
                    icon = Icons.Rounded.Favorite,
                    accentColor = WaselBrandColors.Danger,
                    subtitle = "في قائمتك",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3D Customer Membership & Preferences Card
        item {
            Wasel3DCard(shape = RoundedCornerShape(20.dp), elevation = 5.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Wasel3DIconBadge(
                            icon = Icons.Rounded.Person,
                            accentColor = WaselBrandColors.BrandOrange,
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                        Text(
                            "بيانات العميل والتسوق",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WaselBrandColors.Ink,
                        )
                    }
                    CustomerInfoLine("نوع الحساب", "مشتري / عميل واصل")
                    CustomerInfoLine("الطلبات المكتملة", "$completedOrders طلب")
                    CustomerInfoLine("عدد الإشعارات غير المقروءة", "${state.notifications.count { !it.isRead }}")
                    CustomerInfoLine("رقم الهاتف المسجل", state.user?.phone.orEmpty().ifBlank { "غير مضاف" })
                }
            }
        }

        // Notifications Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Wasel3DIconBadge(
                        icon = Icons.Rounded.Notifications,
                        accentColor = WaselBrandColors.BrandOrange,
                        size = 32.dp,
                        iconSize = 18.dp,
                    )
                    Text(
                        "الإشعارات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = WaselBrandColors.Ink,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "تحديث الإشعارات",
                        tint = WaselBrandColors.BrandOrangeDeep,
                    )
                }
            }
        }
        if (state.notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد إشعارات",
                    subtitle = "ستصلك تنبيهات قبول وتجهيز وتوصيل طلباتك هنا.",
                    icon = Icons.Rounded.Notifications,
                )
            }
        } else {
            items(state.notifications, key = { it.id }) { ntf ->
                Wasel3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = if (ntf.isRead) 3.dp else 6.dp,
                    topColor = if (ntf.isRead) Color(0xFFFFF8EC) else Color(0xFFFFEFE0),
                    bottomColor = if (ntf.isRead) Color(0xFFEBDBC2) else Color(0xFFF3D4B0),
                    onClick = { if (!ntf.isRead) onMarkNotificationRead(ntf.id) },
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (ntf.isRead) Icons.Rounded.CheckCircle else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = if (ntf.isRead) WaselBrandColors.Muted else WaselBrandColors.BrandOrange,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(ntf.title, style = MaterialTheme.typography.labelLarge, color = WaselBrandColors.Ink, fontWeight = FontWeight.Bold)
                        }
                        Text(ntf.body, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Muted)
                    }
                }
            }
        }
        item {
            FirebaseSyncCard(role = "CUSTOMER")
        }
        item {
            Wasel3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_logout_button"),
                shape = RoundedCornerShape(16.dp),
                elevation = 4.dp,
                topColor = Color(0xFFFFF0EE),
                bottomColor = Color(0xFFF5D8D3),
                onClick = onLogout,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج", tint = WaselBrandColors.Danger)
                    Text("  تسجيل الخروج", color = WaselBrandColors.Danger, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun CustomerInfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Muted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Ink, fontWeight = FontWeight.Bold)
    }
}
