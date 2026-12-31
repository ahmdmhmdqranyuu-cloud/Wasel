package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountingEngine
import com.example.data.Category
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.DeliveryType
import com.example.data.DeliveryZone
import com.example.data.LedgerEntry
import com.example.data.LocationHelper
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.Store
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PhotoUploadButton
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselEmerald
import kotlinx.coroutines.launch

@Composable
fun VendorDashboardScreen(
    stores: List<Store>,
    products: List<Product>,
    orders: List<MarketplaceOrder>,
    ledger: List<LedgerEntry>,
    categories: List<Category>,
    zones: List<DeliveryZone>,
    workerBaseUrl: String,
    onBack: () -> Unit,
    onRegisterStore: (Store) -> Unit,
    onToggleOpen: (String, Boolean) -> Unit,
    onUpdateImages: (storeId: String, logo: String?, cover: String?) -> Unit,
    onSaveProduct: (Product) -> Unit,
    onToggleProductAvailable: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (MarketplaceOrder, OrderStatus, String, Boolean) -> Unit,
    onMessage: (String) -> Unit,
    showBackButton: Boolean = true,
) {
    if (showBackButton) BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var tab by remember { mutableIntStateOf(0) } // 0 Orders, 1 Products, 2 Store/Reports
    var showAddProduct by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var selectedStoreIdx by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            }
            Text(s.vendorPortal, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }

        if (stores.isEmpty()) {
            VendorRegisterForm(
                categories = categories,
                zones = zones,
                workerBaseUrl = workerBaseUrl,
                onSubmit = onRegisterStore,
                onMessage = onMessage,
            )
            return@Column
        }

        val safeIdx = selectedStoreIdx.coerceIn(0, stores.lastIndex)
        val store = stores[safeIdx]
        val storeProducts = products.filter { it.storeId == store.id }
        val storeOrders = orders.filter { it.storeId == store.id }
        val pendingCount = storeOrders.count { it.parsedStatus() == OrderStatus.PENDING }
        val todaySales = storeOrders.filter { it.parsedStatus() != OrderStatus.CANCELLED }.sumOf { it.total }
        val activeProductsCount = storeProducts.count { it.available }

        // Reference-styled Merchant Store Header + Soft Peach Hero Banner + 3 KPI Cards
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = store.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            StatusPill(
                                text = if (store.status == "APPROVED") "متجر نشط ومعتمد" else store.status,
                                containerColor = if (store.status == "APPROVED") WaselEmerald.copy(alpha = 0.14f) else WaselAmber.copy(alpha = 0.2f),
                                contentColor = if (store.status == "APPROVED") WaselEmerald else Color(0xFF92400E),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (store.openNow) s.openNow else s.closed,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (store.openNow) WaselEmerald else Color(0xFF6B7280),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(6.dp))
                            Switch(checked = store.openNow, onCheckedChange = { onToggleOpen(store.id, it) })
                        }
                    }
                    if (stores.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(stores.indices.toList()) { i ->
                                FilterChip(
                                    selected = safeIdx == i,
                                    onClick = { selectedStoreIdx = i },
                                    label = { Text(stores[i].nameAr, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }

            // 3 KPI Summary Strip matching the merchant mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("المبيعات", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6F767E))
                        Text(
                            AccountingEngine.formatMoney(todaySales, s.isRtl),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.aistudio.wasel.core.ui.theme.WaselBrandColors.BrandOrange,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("الطلبات", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6F767E))
                        Text(
                            "${storeOrders.size}" + if (pendingCount > 0) " ($pendingCount جديد)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("منتجات نشطة", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6F767E))
                        Text(
                            "$activeProductsCount / ${storeProducts.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("الطلبات (${storeOrders.size})") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("المنتجات (${storeProducts.size})") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("التحليلات والتقارير") })
            }
        }

        when (tab) {
            0 -> if (storeOrders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (s.isRtl) "لا توجد طلبات لهذا المتجر بعد" else "No orders for this store yet",
                    subtitle = if (s.isRtl) "اطلب من شاشة العميل ليظهر الطلب هنا فوراً" else "Place an order from Customer Home to see it here",
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(storeOrders, key = { it.id }) { order ->
                        val status = order.parsedStatus()
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${order.id} · ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OrderStatusPill(status)
                                }
                                if (order.customerPhone.isNotBlank()) {
                                    Text(
                                        "هاتف العميل: ${order.customerPhone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "العنوان: ${order.deliveryAddress} · ${AccountingEngine.formatMoney(order.total, s.isRtl)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val itemsSummary = order.items.joinToString(" · ") { item ->
                                    val n = item["name"] as? String ?: ""
                                    val q = (item["qty"] as? Number)?.toInt() ?: 1
                                    "$q× $n"
                                }
                                if (itemsSummary.isNotBlank()) {
                                    Text(itemsSummary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                }
                            Text(
                                "صافي المتجر: ${AccountingEngine.formatMoney(order.vendorNet, s.isRtl)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaselEmerald,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (status == OrderStatus.PENDING) {
                                    Button(onClick = { onUpdateOrderStatus(order, OrderStatus.ACCEPTED, "", false) }) { Text("قبول الطلب") }
                                    OutlinedButton(onClick = { onUpdateOrderStatus(order, OrderStatus.CANCELLED, "اعتذر المتجر", false) }) { Text("رفض") }
                                } else if (status == OrderStatus.ACCEPTED) {
                                    Button(onClick = { onUpdateOrderStatus(order, OrderStatus.PREPARING, "", false) }) { Text("بدء التجهيز") }
                                } else if (status == OrderStatus.PREPARING) {
                                    Button(onClick = {
                                        val next = if (order.deliveryType == DeliveryType.PLATFORM.name) OrderStatus.WAITING_FOR_DRIVER else OrderStatus.READY
                                        onUpdateOrderStatus(order, next, "", false)
                                    }) { Text(if (order.deliveryType == DeliveryType.PLATFORM.name) "إرسال للدليفري" else "جاهز") }
                                } else if (status == OrderStatus.READY && order.deliveryType == DeliveryType.STORE.name) {
                                    Button(onClick = { onUpdateOrderStatus(order, OrderStatus.DELIVERED, "", true) }) { Text("تم التسليم") }
                                }
                            }
                        }
                        }
                    }
                }
            }
            1 -> Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Button(
                    onClick = { showAddProduct = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vendor_add_product_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة منتج جديد")
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(storeProducts, key = { it.id }) { prod ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(prod.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${AccountingEngine.formatMoney(prod.price, s.isRtl)} · مخزون: ${prod.stock}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    StatusPill(
                                        text = if (prod.available) "متاح" else "غير متاح",
                                        containerColor = if (prod.available) WaselEmerald.copy(alpha = 0.14f) else Color(0xFFE5E7EB),
                                        contentColor = if (prod.available) WaselEmerald else Color(0xFF4B5563),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = prod.available,
                                            onCheckedChange = { onToggleProductAvailable(prod.id, it) },
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (prod.available) "معروض" else "مخفي", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = { editingProduct = prod },
                                            modifier = Modifier.testTag("vendor_edit_price_${prod.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("تعديل السعر")
                                        }
                                        IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> VendorSalesAnalyticsSection(
                storeId = store.id,
                storeOrders = storeOrders,
                ledger = ledger,
                workerBaseUrl = workerBaseUrl,
                isRtl = s.isRtl,
                onUpdateImages = onUpdateImages,
                onMessage = onMessage,
            )
        }
    }

    if (showAddProduct && stores.isNotEmpty()) {
        val store = stores[selectedStoreIdx.coerceIn(0, stores.lastIndex)]
        var nameAr by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("") }
        var origPriceText by remember { mutableStateOf("") }
        var stockText by remember { mutableStateOf("20") }
        var desc by remember { mutableStateOf("") }
        var imageUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddProduct = false },
            title = { Text("إضافة منتج جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المنتج") })
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("السعر") })
                    OutlinedTextField(value = origPriceText, onValueChange = { origPriceText = it }, label = { Text("السعر قبل الخصم (اختياري)") })
                    OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("المخزون") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") })
                    PhotoUploadButton(workerBaseUrl, if (imageUrl.isBlank()) "رفع صورة المنتج" else "تم رفع الصورة ✓", { imageUrl = it }, onMessage)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (nameAr.isNotBlank() && price > 0) {
                        onSaveProduct(
                            Product(
                                storeId = store.id,
                                categoryId = store.categoryId,
                                nameAr = nameAr,
                                nameEn = nameAr,
                                descriptionAr = desc,
                                price = price,
                                originalPrice = origPriceText.toDoubleOrNull() ?: 0.0,
                                imageUrls = if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList(),
                                stock = stockText.toLongOrNull() ?: 0L,
                                available = true,
                            )
                        )
                        showAddProduct = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddProduct = false }) { Text("إلغاء") } },
        )
    }

    editingProduct?.let { prod ->
        var nameAr by remember(prod.id) { mutableStateOf(prod.nameAr) }
        var priceText by remember(prod.id) { mutableStateOf(prod.price.toString()) }
        var origPriceText by remember(prod.id) { mutableStateOf(if (prod.originalPrice > 0) prod.originalPrice.toString() else "") }
        var stockText by remember(prod.id) { mutableStateOf(prod.stock.toString()) }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text("تعديل المنتج والسعر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المنتج") })
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("السعر الجديد (ج.م)") })
                    OutlinedTextField(value = origPriceText, onValueChange = { origPriceText = it }, label = { Text("السعر قبل الخصم") })
                    OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("المخزون") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newPrice = priceText.toDoubleOrNull() ?: prod.price
                    if (nameAr.isNotBlank() && newPrice > 0) {
                        onSaveProduct(
                            prod.copy(
                                nameAr = nameAr.trim(),
                                price = newPrice,
                                originalPrice = origPriceText.toDoubleOrNull() ?: 0.0,
                                stock = stockText.toLongOrNull() ?: prod.stock,
                            )
                        )
                        editingProduct = null
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun VendorRegisterForm(
    categories: List<Category>,
    zones: List<DeliveryZone>,
    workerBaseUrl: String,
    onSubmit: (Store) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameAr by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("20") }
    var catId by remember { mutableStateOf(categories.firstOrNull()?.id ?: DEFAULT_CATEGORIES.first().slug) }
    var logoUrl by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf(0.0) }
    var lng by remember { mutableStateOf(0.0) }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            scope.launch { LocationHelper.getCurrentLocation(context).onSuccess { (a, b) -> lat = a; lng = b } }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("تسجيل متجر جديد", style = MaterialTheme.typography.titleLarge)
            Text("لن يظهر متجرك للعملاء قبل موافقة الإدارة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المتجر") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم التواصل") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("عنوان المتجر") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = feeText, onValueChange = { feeText = it }, label = { Text("رسوم التوصيل الافتراضية") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف النشاط") }, modifier = Modifier.fillMaxWidth()) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoUploadButton(workerBaseUrl, if (logoUrl.isBlank()) "رفع الشعار" else "تم الرفع ✓", { logoUrl = it }, onMessage)
                OutlinedButton(onClick = { locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (lat != 0.0) "GPS ✓" else "الموقع")
                }
            }
        }
        item {
            Button(
                onClick = {
                    if (nameAr.isNotBlank() && address.isNotBlank()) {
                        onSubmit(
                            Store(
                                nameAr = nameAr,
                                nameEn = nameAr,
                                descriptionAr = desc,
                                categoryId = catId,
                                phone = phone,
                                address = address,
                                zoneId = zones.firstOrNull()?.id.orEmpty(),
                                latitude = lat,
                                longitude = lng,
                                logoUrl = logoUrl,
                                deliveryFee = feeText.toDoubleOrNull() ?: 20.0,
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("إرسال طلب تسجيل المتجر") }
        }
    }
}
