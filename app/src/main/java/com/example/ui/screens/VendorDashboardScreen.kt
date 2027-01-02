package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.data.AccountingEngine
import com.example.data.Category
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.DeliveryZone
import com.example.data.LedgerEntry
import com.example.data.LocationHelper
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.Store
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
    onUpdateStoreDetails: (
        storeId: String,
        nameAr: String,
        descriptionAr: String,
        phone: String,
        address: String,
        deliveryFee: Double,
        minOrder: Double,
        estimatedMinutes: Long,
        deliveryType: String,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateImages: (storeId: String, logo: String?, cover: String?) -> Unit,
    onSaveProduct: (Product) -> Unit,
    onToggleProductAvailable: (String, Boolean) -> Unit,
    onAdjustProductStock: (String, Long) -> Unit = { _, _ -> },
    onDuplicateProduct: (String) -> Unit = {},
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (MarketplaceOrder, OrderStatus, String, Boolean) -> Unit,
    onMessage: (String) -> Unit,
    showBackButton: Boolean = true,
) {
    if (showBackButton) BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var tab by remember { mutableIntStateOf(0) } // 0 Orders, 1 Products, 2 Analytics, 3 Store Settings
    var ordersFilter by remember { mutableIntStateOf(0) }
    var productsFilter by remember { mutableIntStateOf(0) }
    var showAddProduct by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var selectedStoreIdx by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (showBackButton) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(s.vendorPortal, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            }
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
        val lowStockCount = storeProducts.count { it.stock <= 5L }
        val todaySales = storeOrders.filter { it.parsedStatus() != OrderStatus.CANCELLED }.sumOf { it.total }
        val activeProductsCount = storeProducts.count { it.available }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Store Header Card
            Surface(
                color = WaselBrandColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, WaselBrandColors.Border),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(store.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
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
                            Switch(
                                checked = store.openNow,
                                onCheckedChange = { onToggleOpen(store.id, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = WaselBrandColors.BrandOrange),
                            )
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

            // 3 KPI Summary Cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MerchantMiniKpi("المبيعات", AccountingEngine.formatMoney(todaySales, s.isRtl), WaselBrandColors.BrandOrange, Modifier.weight(1f))
                MerchantMiniKpi(
                    "الطلبات",
                    "${storeOrders.size}" + if (pendingCount > 0) " ($pendingCount)" else "",
                    WaselBrandColors.Ink,
                    Modifier.weight(1f),
                )
                MerchantMiniKpi("منتجات نشطة", "$activeProductsCount / ${storeProducts.size}", WaselEmerald, Modifier.weight(1f))
            }

            // Quick Actions Row
            VendorQuickActionsRow(
                pendingOrdersCount = pendingCount,
                lowStockCount = lowStockCount,
                onAddProduct = {
                    tab = 1
                    showAddProduct = true
                },
                onOpenNewOrders = {
                    tab = 0
                    ordersFilter = 1
                },
                onOpenLowStock = {
                    tab = 1
                    productsFilter = 3
                },
                onOpenReports = { tab = 2 },
            )

            // 4-Tab Bar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("الطلبات (${storeOrders.size})") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("المنتجات (${storeProducts.size})") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("التحليلات") })
                FilterChip(selected = tab == 3, onClick = { tab = 3 }, label = { Text("إعدادات المتجر") })
            }
        }

        when (tab) {
            0 -> VendorOrdersSection(
                orders = storeOrders,
                filterIndex = ordersFilter,
                onFilterChange = { ordersFilter = it },
                isRtl = s.isRtl,
                onUpdateOrderStatus = onUpdateOrderStatus,
                onMessage = onMessage,
            )
            1 -> VendorProductsSection(
                products = storeProducts,
                filterIndex = productsFilter,
                onFilterChange = { productsFilter = it },
                isRtl = s.isRtl,
                onAddClick = { showAddProduct = true },
                onEditClick = { editingProduct = it },
                onToggleAvailable = onToggleProductAvailable,
                onAdjustStock = onAdjustProductStock,
                onDuplicateProduct = onDuplicateProduct,
                onDeleteProduct = onDeleteProduct,
            )
            2 -> VendorSalesAnalyticsSection(
                storeId = store.id,
                storeOrders = storeOrders,
                ledger = ledger,
                workerBaseUrl = workerBaseUrl,
                isRtl = s.isRtl,
                onUpdateImages = onUpdateImages,
                onMessage = onMessage,
            )
            3 -> VendorStoreSettingsSection(
                store = store,
                workerBaseUrl = workerBaseUrl,
                onSaveDetails = onUpdateStoreDetails,
                onUpdateImages = onUpdateImages,
                onMessage = onMessage,
            )
        }
    }

    if (showAddProduct && stores.isNotEmpty()) {
        val store = stores[selectedStoreIdx.coerceIn(0, stores.lastIndex)]
        VendorProductFormDialog(
            initialProduct = null,
            store = store,
            workerBaseUrl = workerBaseUrl,
            saveLabel = s.save,
            onDismiss = { showAddProduct = false },
            onSave = onSaveProduct,
            onMessage = onMessage,
        )
    }

    editingProduct?.let { prod ->
        val store = stores[selectedStoreIdx.coerceIn(0, stores.lastIndex)]
        VendorProductFormDialog(
            initialProduct = prod,
            store = store,
            workerBaseUrl = workerBaseUrl,
            saveLabel = s.save,
            onDismiss = { editingProduct = null },
            onSave = onSaveProduct,
            onMessage = onMessage,
        )
    }
}

@Composable
private fun MerchantMiniKpi(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WaselBrandColors.Surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.2.dp, WaselBrandColors.Border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
        }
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
