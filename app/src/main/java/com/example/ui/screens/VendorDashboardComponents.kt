package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.data.AccountingEngine
import com.example.data.DeliveryType
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.Store
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PhotoUploadButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.WaselEmerald

private fun dialPhone(context: Context, phone: String) {
    val clean = phone.trim()
    if (clean.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    }
}

private fun copyToClipboard(context: Context, label: String, text: String, onMessage: (String) -> Unit) {
    runCatching {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onMessage("تم نسخ رقم الطلب #$text")
    }
}

@Composable
fun VendorQuickActionsRow(
    pendingOrdersCount: Int,
    lowStockCount: Int,
    onAddProduct: () -> Unit,
    onOpenNewOrders: () -> Unit,
    onOpenLowStock: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VendorQuickTile(
            label = "إضافة منتج",
            icon = Icons.Rounded.Add,
            filled = true,
            onClick = onAddProduct,
            testTag = "vendor_quick_add",
        )
        VendorQuickTile(
            label = "طلبات جديدة",
            icon = Icons.AutoMirrored.Rounded.Assignment,
            badgeCount = pendingOrdersCount,
            onClick = onOpenNewOrders,
            testTag = "vendor_quick_orders",
        )
        VendorQuickTile(
            label = "المخزون",
            icon = Icons.Rounded.Inventory2,
            badgeCount = lowStockCount,
            badgeColor = Color(0xFFB45309),
            onClick = onOpenLowStock,
            testTag = "vendor_quick_stock",
        )
        VendorQuickTile(
            label = "التقارير",
            icon = Icons.Rounded.BarChart,
            onClick = onOpenReports,
            testTag = "vendor_quick_reports",
        )
    }
}

@Composable
private fun VendorQuickTile(
    label: String,
    icon: ImageVector,
    filled: Boolean = false,
    badgeCount: Int = 0,
    badgeColor: Color = WaselBrandColors.BrandOrange,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (filled) WaselBrandColors.BrandOrange else Color.White,
                border = if (filled) null else BorderStroke(1.25.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.5f)),
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (filled) Color.White else WaselBrandColors.BrandOrange,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text("$badgeCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = WaselBrandColors.Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VendorOrdersSection(
    orders: List<MarketplaceOrder>,
    filterIndex: Int,
    onFilterChange: (Int) -> Unit,
    isRtl: Boolean,
    onUpdateOrderStatus: (MarketplaceOrder, OrderStatus, String, Boolean) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var acceptTarget by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var rejectTarget by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var selectedPrepMins by remember { mutableIntStateOf(20) }
    var rejectReason by remember { mutableStateOf("") }

    val pendingCount = orders.count { it.parsedStatus() == OrderStatus.PENDING }
    val activeCount = orders.count {
        it.parsedStatus() in setOf(
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.WAITING_FOR_DRIVER,
            OrderStatus.READY,
            OrderStatus.DRIVER_ASSIGNED,
            OrderStatus.PICKED_UP,
            OrderStatus.ON_THE_WAY,
        )
    }
    val filtered = remember(orders, filterIndex) {
        when (filterIndex) {
            1 -> orders.filter { it.parsedStatus() == OrderStatus.PENDING }
            2 -> orders.filter {
                it.parsedStatus() in setOf(
                    OrderStatus.ACCEPTED,
                    OrderStatus.PREPARING,
                    OrderStatus.WAITING_FOR_DRIVER,
                    OrderStatus.READY,
                    OrderStatus.DRIVER_ASSIGNED,
                    OrderStatus.PICKED_UP,
                    OrderStatus.ON_THE_WAY,
                )
            }
            3 -> orders.filter { it.parsedStatus() == OrderStatus.DELIVERED }
            4 -> orders.filter { it.parsedStatus() == OrderStatus.CANCELLED }
            else -> orders
        }
    }

    acceptTarget?.let { ord ->
        AlertDialog(
            onDismissRequest = { acceptTarget = null },
            title = { Text("قبول الطلب #${ord.id.takeLast(6)}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("اختر وقت التجهيز المتوقع للطلب:", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(15, 20, 30, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = selectedPrepMins == mins,
                                onClick = { selectedPrepMins = mins },
                                label = { Text("$mins د") },
                                modifier = Modifier.testTag("vendor_prep_chip_$mins"),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(ord, OrderStatus.ACCEPTED, "وقت التجهيز: $selectedPrepMins دقيقة", false)
                        onMessage("تم قبول الطلب وتحديد وقت التجهيز $selectedPrepMins دقيقة")
                        acceptTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_confirm_accept_order"),
                ) { Text("تأكيد القبول") }
            },
            dismissButton = {
                TextButton(onClick = { acceptTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    rejectTarget?.let { ord ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("رفض الطلب #${ord.id.takeLast(6)}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("المنتج غير متوفر", "ضغط طلبات", "إغلاق مؤقت").forEach { preset ->
                            FilterChip(
                                selected = rejectReason == preset,
                                onClick = { rejectReason = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("سبب الرفض") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(ord, OrderStatus.CANCELLED, rejectReason.ifBlank { "اعتذر المتجر" }, false)
                        rejectReason = ""
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("تأكيد الرفض") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(selected = filterIndex == 0, onClick = { onFilterChange(0) }, label = { Text("الكل (${orders.size})") })
                FilterChip(selected = filterIndex == 1, onClick = { onFilterChange(1) }, label = { Text("جديدة ($pendingCount)") })
                FilterChip(selected = filterIndex == 2, onClick = { onFilterChange(2) }, label = { Text("جارية ($activeCount)") })
                FilterChip(selected = filterIndex == 3, onClick = { onFilterChange(3) }, label = { Text("مكتملة") })
                FilterChip(selected = filterIndex == 4, onClick = { onFilterChange(4) }, label = { Text("ملغاة") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = if (isRtl) "لا توجد طلبات ضمن هذا الفلتر" else "No orders matching filter",
                    subtitle = if (isRtl) "اطلب من شاشة العميل ليظهر الطلب هنا فوراً" else "Place an order from Customer Home to see it here",
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val status = order.parsedStatus()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WaselBrandColors.Surface,
                    border = BorderStroke(
                        width = if (status == OrderStatus.PENDING) 1.5.dp else 1.2.dp,
                        color = if (status == OrderStatus.PENDING) WaselBrandColors.BrandOrange else WaselBrandColors.Border,
                    ),
                    shadowElevation = if (status == OrderStatus.PENDING) 7.dp else 4.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "#${order.id.takeLast(6)} · ${order.customerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                IconButton(
                                    onClick = { copyToClipboard(context, "order_id", order.id, onMessage) },
                                    modifier = Modifier.testTag("vendor_copy_order_${order.id}"),
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "نسخ رقم الطلب",
                                        modifier = Modifier.size(16.dp),
                                        tint = WaselBrandColors.Muted,
                                    )
                                }
                            }
                            OrderStatusPill(status)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (order.customerPhone.isNotBlank()) {
                                    Text(
                                        "هاتف العميل: ${order.customerPhone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "العنوان: ${order.deliveryAddress}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (order.customerPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { dialPhone(context, order.customerPhone) },
                                    modifier = Modifier.testTag("vendor_call_customer_${order.id}"),
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "اتصال بالعميل", tint = WaselBrandColors.BrandOrange)
                                }
                            }
                        }

                        if (order.notes.isNotBlank()) {
                            Surface(color = WaselBrandColors.BrandPeach, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    "ملاحظات العميل: ${order.notes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WaselBrandColors.BrandOrangeDeep,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        val itemsSummary = order.items.joinToString(" · ") { item ->
                            val n = item["name"] as? String ?: ""
                            val q = (item["qty"] as? Number)?.toInt() ?: 1
                            "$q× $n"
                        }
                        if (itemsSummary.isNotBlank()) {
                            Surface(color = WaselBrandColors.SurfaceVariant, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, WaselBrandColors.Border)) {
                                Text(
                                    itemsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "صافي المتجر: ${AccountingEngine.formatMoney(order.vendorNet, isRtl)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaselEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            StatusPill(
                                text = if (order.deliveryType == DeliveryType.PLATFORM.name) "توصيل المنصة" else "توصيل المتجر",
                                containerColor = Color(0xFFF3F4F6),
                                contentColor = WaselBrandColors.Ink,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            when (status) {
                                OrderStatus.PENDING -> {
                                    Button(
                                        onClick = { acceptTarget = order },
                                        colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("vendor_accept_${order.id}"),
                                    ) { Text("قبول الطلب", fontWeight = FontWeight.Bold) }
                                    OutlinedButton(
                                        onClick = { rejectTarget = order },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_reject_${order.id}"),
                                    ) { Text("رفض") }
                                }
                                OrderStatus.ACCEPTED -> {
                                    Button(
                                        onClick = { onUpdateOrderStatus(order, OrderStatus.PREPARING, "", false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) { Text("بدء التجهيز", fontWeight = FontWeight.Bold) }
                                }
                                OrderStatus.PREPARING -> {
                                    Button(
                                        onClick = {
                                            val next = if (order.deliveryType == DeliveryType.PLATFORM.name) OrderStatus.WAITING_FOR_DRIVER else OrderStatus.READY
                                            onUpdateOrderStatus(order, next, "", false)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (order.deliveryType == DeliveryType.PLATFORM.name) "جاهز وإرسال للدليفري" else "الطلب جاهز",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                OrderStatus.READY -> if (order.deliveryType == DeliveryType.STORE.name) {
                                    Button(
                                        onClick = { onUpdateOrderStatus(order, OrderStatus.DELIVERED, "", true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) { Text("تأكيد التسليم") }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VendorProductsSection(
    products: List<Product>,
    filterIndex: Int,
    onFilterChange: (Int) -> Unit,
    isRtl: Boolean,
    onAddClick: () -> Unit,
    onEditClick: (Product) -> Unit,
    onToggleAvailable: (String, Boolean) -> Unit,
    onAdjustStock: (String, Long) -> Unit,
    onDuplicateProduct: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }

    val lowStockCount = remember(products) { products.count { it.stock <= 5L } }
    val filtered = remember(products, search, filterIndex) {
        val q = search.trim()
        products.filter { p ->
            val matchQ = q.isEmpty() || p.nameAr.contains(q, ignoreCase = true) || p.nameEn.contains(q, ignoreCase = true)
            val matchF = when (filterIndex) {
                1 -> p.available
                2 -> !p.available
                3 -> p.stock <= 5L
                4 -> p.discountPercent() > 0
                else -> true
            }
            matchQ && matchF
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("تأكيد حذف المنتج") },
            text = { Text("هل تريد حذف «${target.nameAr}» نهائياً من قائمة المتجر؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vendor_add_product_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("إضافة منتج جديد", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
            placeholder = { Text("ابحث في منتجات المتجر...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("vendor_product_search_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(selected = filterIndex == 0, onClick = { onFilterChange(0) }, label = { Text("الكل (${products.size})") })
            FilterChip(selected = filterIndex == 1, onClick = { onFilterChange(1) }, label = { Text("متاح") })
            FilterChip(selected = filterIndex == 2, onClick = { onFilterChange(2) }, label = { Text("مخفي") })
            FilterChip(selected = filterIndex == 3, onClick = { onFilterChange(3) }, label = { Text("مخزون منخفض ($lowStockCount)") })
            FilterChip(selected = filterIndex == 4, onClick = { onFilterChange(4) }, label = { Text("عروض وخصومات") })
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Inventory2,
                title = "لا توجد منتجات مطابقة",
                subtitle = "أضف منتجاً جديداً أو عدّل خيارات البحث والتصفية.",
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filtered, key = { it.id }) { prod ->
                    val discount = prod.discountPercent()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = WaselBrandColors.Surface,
                        shadowElevation = 5.dp,
                        border = BorderStroke(1.2.dp, if (prod.stock <= 5L) Color(0xFFF59E0B) else WaselBrandColors.Border),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)).background(WaselBrandColors.BrandPeach),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val img = prod.imageUrls.firstOrNull().orEmpty()
                                    if (img.isNotBlank()) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = prod.nameAr,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = WaselBrandColors.BrandOrange)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            prod.nameAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (discount > 0) {
                                            Surface(color = Color(0xFFDC2626), shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    "خصم $discount%",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            AccountingEngine.formatMoney(prod.price, isRtl),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WaselBrandColors.BrandOrange,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        if (prod.originalPrice > prod.price) {
                                            Text(
                                                AccountingEngine.formatMoney(prod.originalPrice, isRtl),
                                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                color = WaselBrandColors.Muted,
                                            )
                                        }
                                    }
                                    if (prod.stock <= 5L) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(13.dp))
                                            Text(
                                                if (prod.stock == 0L) "نفد المخزون" else "مخزون منخفض: ${prod.stock}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFB45309),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                Switch(
                                    checked = prod.available,
                                    onCheckedChange = { onToggleAvailable(prod.id, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = WaselBrandColors.BrandOrange),
                                )
                            }

                            // Quick stock stepper + actions row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("المخزون:", style = MaterialTheme.typography.labelMedium, color = WaselBrandColors.Muted)
                                    IconButton(
                                        onClick = { onAdjustStock(prod.id, -1L) },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("stock_dec_${prod.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "إنقاص المخزون", modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        "${prod.stock}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    IconButton(
                                        onClick = { onAdjustStock(prod.id, 1L) },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("stock_inc_${prod.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "زيادة المخزون", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onDuplicateProduct(prod.id) },
                                        modifier = Modifier.testTag("vendor_duplicate_${prod.id}"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ المنتج", modifier = Modifier.size(18.dp), tint = WaselBrandColors.Ink)
                                    }
                                    IconButton(
                                        onClick = { onEditClick(prod) },
                                        modifier = Modifier.testTag("vendor_edit_price_${prod.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل المنتج", modifier = Modifier.size(18.dp), tint = WaselBrandColors.BrandOrange)
                                    }
                                    IconButton(
                                        onClick = { deleteTarget = prod },
                                        modifier = Modifier.testTag("vendor_delete_${prod.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المنتج", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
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

@Composable
fun VendorStoreSettingsSection(
    store: Store,
    workerBaseUrl: String,
    onSaveDetails: (
        storeId: String,
        nameAr: String,
        descriptionAr: String,
        phone: String,
        address: String,
        deliveryFee: Double,
        minOrder: Double,
        estimatedMinutes: Long,
        deliveryType: String,
    ) -> Unit,
    onUpdateImages: (storeId: String, logo: String?, cover: String?) -> Unit,
    onMessage: (String) -> Unit,
) {
    var nameAr by remember(store.id) { mutableStateOf(store.nameAr) }
    var desc by remember(store.id) { mutableStateOf(store.descriptionAr) }
    var phone by remember(store.id) { mutableStateOf(store.phone) }
    var address by remember(store.id) { mutableStateOf(store.address) }
    var deliveryFee by remember(store.id) { mutableStateOf(store.deliveryFee.toString()) }
    var minOrder by remember(store.id) { mutableStateOf(store.minOrder.toString()) }
    var estMinutes by remember(store.id) { mutableStateOf(store.estimatedMinutes.toString()) }
    var deliveryType by remember(store.id) { mutableStateOf(store.deliveryType) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WaselBrandColors.Surface,
                shadowElevation = 6.dp,
                border = BorderStroke(1.2.dp, WaselBrandColors.Border),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = WaselBrandColors.BrandOrange)
                        Text("إعدادات المتجر والتوصيل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المتجر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف النشاط") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم هاتف المتجر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deliveryFee,
                            onValueChange = { deliveryFee = it },
                            label = { Text("رسوم التوصيل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = minOrder,
                            onValueChange = { minOrder = it },
                            label = { Text("الحد الأدنى للطلب") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = estMinutes,
                        onValueChange = { estMinutes = it.filter(Char::isDigit) },
                        label = { Text("متوسط وقت التجهيز (دقائق)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("طريقة التوصيل:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = deliveryType == DeliveryType.PLATFORM.name,
                            onClick = { deliveryType = DeliveryType.PLATFORM.name },
                            label = { Text("مناديب المنصة") },
                        )
                        FilterChip(
                            selected = deliveryType == DeliveryType.STORE.name,
                            onClick = { deliveryType = DeliveryType.STORE.name },
                            label = { Text("توصيل المتجر الخاص") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhotoUploadButton(workerBaseUrl, "تحديث الشعار", { onUpdateImages(store.id, it, null) }, onMessage)
                        PhotoUploadButton(workerBaseUrl, "تحديث الغلاف", { onUpdateImages(store.id, null, it) }, onMessage)
                    }
                    Button(
                        onClick = {
                            onSaveDetails(
                                store.id,
                                nameAr,
                                desc,
                                phone,
                                address,
                                deliveryFee.toDoubleOrNull() ?: store.deliveryFee,
                                minOrder.toDoubleOrNull() ?: store.minOrder,
                                estMinutes.toLongOrNull() ?: store.estimatedMinutes,
                                deliveryType,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vendor_save_store_settings"),
                    ) { Text("حفظ إعدادات المتجر", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun VendorProductFormDialog(
    initialProduct: Product?,
    store: Store,
    workerBaseUrl: String,
    saveLabel: String,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit,
    onMessage: (String) -> Unit,
) {
    var nameAr by remember(initialProduct?.id) { mutableStateOf(initialProduct?.nameAr.orEmpty()) }
    var priceText by remember(initialProduct?.id) { mutableStateOf(initialProduct?.price?.toString().orEmpty()) }
    var origPriceText by remember(initialProduct?.id) {
        mutableStateOf(if ((initialProduct?.originalPrice ?: 0.0) > 0.0) initialProduct!!.originalPrice.toString() else "")
    }
    var stockText by remember(initialProduct?.id) { mutableStateOf((initialProduct?.stock ?: 20L).toString()) }
    var desc by remember(initialProduct?.id) { mutableStateOf(initialProduct?.descriptionAr.orEmpty()) }
    var imageUrl by remember(initialProduct?.id) { mutableStateOf(initialProduct?.imageUrls?.firstOrNull().orEmpty()) }
    var bestseller by remember(initialProduct?.id) { mutableStateOf(initialProduct?.bestseller ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProduct == null) "إضافة منتج جديد" else "تعديل المنتج والسعر", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المنتج") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("السعر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = origPriceText,
                        onValueChange = { origPriceText = it },
                        label = { Text("قبل الخصم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit) },
                    label = { Text("المخزون") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("تمييز كـ «الأكثر مبيعاً»", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = bestseller,
                        onCheckedChange = { bestseller = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = WaselBrandColors.BrandOrange),
                    )
                }
                PhotoUploadButton(
                    workerBaseUrl,
                    if (imageUrl.isBlank()) "رفع صورة المنتج" else "تم رفع الصورة ✓",
                    { imageUrl = it },
                    onMessage,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (nameAr.isNotBlank() && price > 0) {
                        val updated = (initialProduct ?: Product(storeId = store.id, categoryId = store.categoryId)).copy(
                            nameAr = nameAr.trim(),
                            nameEn = initialProduct?.nameEn?.ifBlank { nameAr.trim() } ?: nameAr.trim(),
                            descriptionAr = desc.trim(),
                            price = price,
                            originalPrice = origPriceText.toDoubleOrNull() ?: 0.0,
                            stock = stockText.toLongOrNull() ?: 0L,
                            imageUrls = if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList(),
                            bestseller = bestseller,
                            available = initialProduct?.available ?: true,
                        )
                        onSave(updated)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(saveLabel, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}
