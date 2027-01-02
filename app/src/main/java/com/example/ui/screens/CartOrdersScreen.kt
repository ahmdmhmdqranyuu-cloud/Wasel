package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountingEngine
import com.example.data.AppConfig
import com.example.data.CartItem
import com.example.data.Coupon
import com.example.data.DeliveryType
import com.example.data.DeliveryZone
import com.example.data.LocationHelper
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ReviewTarget
import com.example.data.SavedAddress
import com.example.data.Store
import com.example.data.enumFromName
import com.example.ui.components.DeliveryRouteCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.RemoteImageOrFallback
import com.example.ui.components.StarRatingRow
import com.example.ui.strings.LocalAppStrings
import kotlinx.coroutines.launch

@Composable
fun CartScreen(
    cart: List<CartItem>,
    coupon: Coupon?,
    config: AppConfig,
    zones: List<DeliveryZone>,
    selectedAddress: SavedAddress?,
    defaultPhone: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdateQty: (index: Int, delta: Int) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onPlaceOrder: (notes: String, phone: String, address: String, lat: Double, lng: Double) -> Unit,
    storeProducts: List<Product> = emptyList(),
    onAddSuggested: (Product, Store) -> Unit = { _, _ -> },
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var couponInput by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }
    var address by remember { mutableStateOf(selectedAddress?.details.orEmpty()) }
    var gpsLat by remember { mutableStateOf(selectedAddress?.lat ?: 0.0) }
    var gpsLng by remember { mutableStateOf(selectedAddress?.lng ?: 0.0) }
    var locationMsg by remember { mutableStateOf<String?>(null) }

    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                LocationHelper.getCurrentLocation(context)
                    .onSuccess { (lat, lng) ->
                        gpsLat = lat
                        gpsLng = lng
                        locationMsg = "${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lng)}"
                    }
                    .onFailure { locationMsg = it.message }
            }
        } else {
            locationMsg = if (s.isRtl) "تم رفض صلاحية الموقع" else "Location permission denied"
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text(s.cart, style = MaterialTheme.typography.headlineMedium)
        }

        if (cart.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.ShoppingCart,
                title = s.emptyCart,
                subtitle = "",
                modifier = Modifier.padding(16.dp),
            )
            return@Column
        }

        val store = cart.first().store
        val zone = zones.firstOrNull { it.id == (selectedAddress?.zoneId ?: store.zoneId) }
        val subtotal = cart.sumOf { it.product.price * it.qty }
        val breakdown = AccountingEngine.calculateOrderTotals(
            subtotal = subtotal,
            coupon = coupon,
            deliveryFee = zone?.deliveryFee ?: store.deliveryFee.takeIf { it > 0 } ?: config.defaultDeliveryFee,
            commissionPercent = config.commissionPercent,
            driverPayout = zone?.driverPayout ?: config.defaultDriverPayout,
            deliveryType = enumFromName(store.deliveryType, DeliveryType.PLATFORM),
        )

        val inCartIds = remember(cart) { cart.map { it.product.id }.toSet() }
        val upsellProducts = remember(storeProducts, inCartIds, store.id) {
            storeProducts.filter { it.storeId == store.id && it.available && it.id !in inCartIds }.take(8)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(store.nameAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            itemsIndexed(cart) { idx, item ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.product.nameAr, style = MaterialTheme.typography.titleSmall)
                            if (item.selectedOption.isNotBlank()) {
                                Text(item.selectedOption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(AccountingEngine.formatMoney(item.product.price * item.qty, s.isRtl), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQty(idx, -1) }) {
                                Icon(if (item.qty <= 1) Icons.Rounded.Delete else Icons.Rounded.Remove, contentDescription = "Minus")
                            }
                            Text("${item.qty}", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onUpdateQty(idx, 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Plus")
                            }
                        }
                    }
                }
            }

            if (upsellProducts.isNotEmpty()) {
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
                                text = if (s.isRtl) "أكمل طلبك" else "Complete your order",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(upsellProducts, key = { "upsell_${it.id}" }) { prod ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.width(156.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RemoteImageOrFallback(
                                            url = prod.imageUrls.firstOrNull().orEmpty(),
                                            fallbackResId = R.drawable.img_hero_market,
                                            contentDescription = if (s.isRtl) prod.nameAr else prod.nameEn.ifBlank { prod.nameAr },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(78.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                        Text(
                                            text = if (s.isRtl) prod.nameAr else prod.nameEn.ifBlank { prod.nameAr },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = AccountingEngine.formatMoney(prod.price, s.isRtl),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        OutlinedButton(
                                            onClick = { onAddSuggested(prod, store) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("cart_suggest_add_${prod.id}"),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = if (s.isRtl) "إضافة ${prod.nameAr}" else "Add ${prod.nameEn.ifBlank { prod.nameAr }}",
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(if (s.isRtl) " أضف" else " Add")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = couponInput,
                        onValueChange = { couponInput = it },
                        label = { Text(s.couponHint) },
                        leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onApplyCoupon(couponInput) },
                        modifier = Modifier.height(52.dp),
                    ) { Text(s.applyCoupon) }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (s.isRtl) "رقم الهاتف" else "Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(if (s.isRtl) "عنوان التوصيل بالتفصيل" else "Delivery address") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            locLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(locationMsg ?: s.useCurrentLocation)
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(s.orderNotes) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryRow(s.subtotal, AccountingEngine.formatMoney(breakdown.subtotal, s.isRtl))
                        if (breakdown.discount > 0) {
                            SummaryRow(s.discount, "-${AccountingEngine.formatMoney(breakdown.discount, s.isRtl)}")
                        }
                        SummaryRow(s.deliveryFee, AccountingEngine.formatMoney(breakdown.deliveryFee, s.isRtl))
                        HorizontalDivider()
                        SummaryRow(s.total, AccountingEngine.formatMoney(breakdown.total, s.isRtl), bold = true)
                        Text(
                            "${if (s.isRtl) "الدفع:" else "Payment:"} ${s.cashOnDelivery}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }

        Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onPlaceOrder(notes, phone, address, gpsLat, gpsLng) },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(54.dp).testTag("place_order_button"),
            ) {
                Text("${s.placeOrderCod} · ${AccountingEngine.formatMoney(breakdown.total, s.isRtl)}")
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun OrdersScreen(
    orders: List<MarketplaceOrder>,
    onCancelOrder: (MarketplaceOrder) -> Unit,
    onReorder: (MarketplaceOrder) -> Unit,
    onRateOrder: (order: MarketplaceOrder, storeRating: Int, driverRating: Int, comment: String) -> Unit,
    onTrackOrder: (MarketplaceOrder) -> Unit = {},
) {
    val s = LocalAppStrings.current
    var tab by remember { mutableIntStateOf(0) }
    var ratingTarget by remember { mutableStateOf<MarketplaceOrder?>(null) }

    val active = orders.filter { !it.parsedStatus().isTerminal() }
    val past = orders.filter { it.parsedStatus().isTerminal() }
    val displayed = if (tab == 0) active else past

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.navOrders, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("${s.activeOrders} (${active.size})") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("${s.pastOrders} (${past.size})") })
        }

        if (displayed.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.ReceiptLong,
                title = s.noOrdersYet,
                subtitle = if (s.isRtl) "طلباتك الحالية والسابقة ستظهر هنا فور إنشائها." else "Your active and past orders will appear here.",
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(displayed, key = { it.id }) { order ->
                    val status = order.parsedStatus()
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.storeName, style = MaterialTheme.typography.titleMedium)
                                    Text("#${order.id.take(6)} · ${AccountingEngine.formatMoney(order.total, s.isRtl)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OrderStatusPill(status)
                            }

                            if (!status.isTerminal()) {
                                DeliveryRouteCard(
                                    storeName = order.storeName,
                                    storeLat = order.storeLat,
                                    storeLng = order.storeLng,
                                    customerAddress = order.deliveryAddress,
                                    customerLat = order.customerLat,
                                    customerLng = order.customerLng,
                                    status = status,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (!status.isTerminal()) {
                                    Button(
                                        onClick = { onTrackOrder(order) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("track_order_button_${order.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (s.isRtl) "تتبع على الخريطة" else "Track Live Map")
                                    }
                                }
                                if (status == OrderStatus.PENDING) {
                                    OutlinedButton(onClick = { onCancelOrder(order) }, modifier = Modifier.height(48.dp)) {
                                        Text(s.cancelOrder)
                                    }
                                }
                                if (status.isTerminal()) {
                                    Button(onClick = { onReorder(order) }, modifier = Modifier.height(48.dp)) {
                                        Text(s.reorder)
                                    }
                                    if (status == OrderStatus.DELIVERED) {
                                        OutlinedButton(onClick = { ratingTarget = order }, modifier = Modifier.height(48.dp)) {
                                            Text(s.rateOrder)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    ratingTarget?.let { order ->
        var storeStars by remember { mutableIntStateOf(5) }
        var driverStars by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { ratingTarget = null },
            title = { Text(s.rateOrder) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(order.storeName, style = MaterialTheme.typography.titleSmall)
                    StarRatingRow(storeStars) { storeStars = it }
                    if (order.driverId.isNotBlank()) {
                        Text(if (s.isRtl) "تقييم المندوب" else "Driver rating", style = MaterialTheme.typography.titleSmall)
                        StarRatingRow(driverStars) { driverStars = it }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(if (s.isRtl) "تعليقك" else "Comment") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRateOrder(order, storeStars, driverStars, comment)
                    ratingTarget = null
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { ratingTarget = null }) { Text(s.cancelOrder) }
            },
        )
    }
}
