package com.aistudio.wasel.merchant

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.MetricCard
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun MerchantOrdersTab(
    orders: List<OrderDto>,
    onAccept: (String, Int) -> Unit,
    onReject: (String, String) -> Unit,
    onPrepare: (String) -> Unit,
    onReady: (String) -> Unit,
) {
    var acceptTarget by remember { mutableStateOf<OrderDto?>(null) }
    var prepMinutesText by remember { mutableStateOf("20") }
    var rejectTarget by remember { mutableStateOf<OrderDto?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    if (acceptTarget != null) {
        AlertDialog(
            onDismissRequest = { acceptTarget = null },
            title = { Text("قبول الطلب #${acceptTarget!!.id}") },
            text = {
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter(Char::isDigit) },
                    label = { Text("وقت التجهيز المتوقع (بالدقائق)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val mins = prepMinutesText.toIntOrNull()?.coerceIn(5, 180) ?: 20
                    onAccept(acceptTarget!!.id, mins)
                    acceptTarget = null
                }) { Text("قبول") }
            },
            dismissButton = { TextButton(onClick = { acceptTarget = null }) { Text("إلغاء") } },
        )
    }

    if (rejectTarget != null) {
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("رفض الطلب #${rejectTarget!!.id}") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("سبب الرفض") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReject(rejectTarget!!.id, rejectReason)
                    rejectTarget = null
                    rejectReason = ""
                }) { Text("تأكيد الرفض") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("إلغاء") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد طلبات واردة",
                    subtitle = "ستظهر الطلبات الجديدة فور إرسالها من تطبيق العملاء.",
                    icon = Icons.Rounded.ReceiptLong,
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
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
                            Text("#${order.id}", style = MaterialTheme.typography.titleMedium)
                            StatusPill(order.status)
                        }
                        Text("العميل: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                        Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "الإجمالي: ${GeoUtils.formatCurrency(order.total)} • صافي المتجر: ${GeoUtils.formatCurrency(order.vendorNet)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (order.status) {
                                "PENDING" -> {
                                    Button(
                                        onClick = { acceptTarget = order },
                                        modifier = Modifier.testTag("accept_order_${order.id}"),
                                    ) { Text("قبول") }
                                    OutlinedButton(onClick = { rejectTarget = order }) { Text("رفض") }
                                }
                                "ACCEPTED" -> {
                                    Button(onClick = { onPrepare(order.id) }) { Text("بدء التجهيز") }
                                    OutlinedButton(onClick = { onReady(order.id) }) { Text("جاهز للمندوب") }
                                }
                                "PREPARING" -> {
                                    Button(
                                        onClick = { onReady(order.id) },
                                        modifier = Modifier.testTag("ready_order_${order.id}"),
                                    ) { Text("جاهز وطلب مندوب") }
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
fun MerchantStoreAndProductsTab(
    state: MerchantUiState,
    vm: MerchantViewModel,
) {
    val store = state.selectedStore
    var showCreateStore by remember { mutableStateOf(false) }
    var storeName by remember { mutableStateOf("") }
    var storeAddress by remember { mutableStateOf("") }
    var storePhone by remember { mutableStateOf("") }
    var storeHours by remember { mutableStateOf("09:00 - 23:00") }

    var showAddProduct by remember { mutableStateOf(false) }
    var prodName by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodStock by remember { mutableStateOf("10") }
    var prodDesc by remember { mutableStateOf("") }

    var editPriceProduct by remember { mutableStateOf<ProductDto?>(null) }
    var editPriceValue by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) vm.uploadProductImage(uri)
    }

    if (editPriceProduct != null) {
        AlertDialog(
            onDismissRequest = { editPriceProduct = null },
            title = { Text("تعديل سعر ${editPriceProduct!!.nameAr}") },
            text = {
                OutlinedTextField(
                    value = editPriceValue,
                    onValueChange = { editPriceValue = it },
                    label = { Text("السعر الجديد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = editPriceValue.toDoubleOrNull()
                    if (p != null && p > 0) vm.updateProductPrice(editPriceProduct!!.id, p)
                    editPriceProduct = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editPriceProduct = null }) { Text("إلغاء") } },
        )
    }

    if (store == null || showCreateStore) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EmptyStateCard(
                    title = "سجّل بيانات متجرك",
                    subtitle = "بعد إرسال المتجر واعتماده من الإدارة سيظهر مباشرة في تطبيق العملاء.",
                    icon = Icons.Rounded.Storefront,
                )
            }
            item {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("اسم المتجر أو المطعم") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = storeAddress,
                    onValueChange = { storeAddress = it },
                    label = { Text("العنوان") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = storePhone,
                    onValueChange = { storePhone = it },
                    label = { Text("هاتف المتجر") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = storeHours,
                    onValueChange = { storeHours = it },
                    label = { Text("ساعات العمل") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Button(
                    onClick = {
                        vm.createStore(storeName, storeAddress, storePhone, storeHours, "restaurants")
                        showCreateStore = false
                    },
                    enabled = storeName.isNotBlank() && storeAddress.isNotBlank() && !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_store_button"),
                ) { Text("تسجيل المتجر") }
            }
        }
        return
    }

    var hoursDraft by remember(store.id, store.openHours) { mutableStateOf(store.openHours) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(store.nameAr, style = MaterialTheme.typography.titleLarge)
                            Text(store.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(store.status)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (store.isOpen) "مفتوح لاستقبال الطلبات" else "مغلق حالياً")
                        Switch(
                            checked = store.isOpen,
                            onCheckedChange = { vm.updateStoreStatus(store.id, it, hoursDraft) },
                            modifier = Modifier.testTag("store_open_switch"),
                        )
                    }
                    OutlinedTextField(
                        value = hoursDraft,
                        onValueChange = { hoursDraft = it },
                        label = { Text("ساعات العمل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = { vm.updateStoreStatus(store.id, store.isOpen, hoursDraft) }) {
                        Text("حفظ ساعات العمل")
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("المنتجات (${state.products.size})", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = { showAddProduct = !showAddProduct },
                    modifier = Modifier.testTag("toggle_add_product_button"),
                ) { Text(if (showAddProduct) "إخفاء النموذج" else "إضافة منتج") }
            }
        }
        if (showAddProduct) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = prodName,
                            onValueChange = { prodName = it },
                            label = { Text("اسم المنتج") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = prodPrice,
                                onValueChange = { prodPrice = it },
                                label = { Text("السعر") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = prodStock,
                                onValueChange = { prodStock = it.filter(Char::isDigit) },
                                label = { Text("المخزون") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = prodDesc,
                            onValueChange = { prodDesc = it },
                            label = { Text("وصف مختصر") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "رفع صورة")
                            Text(if (state.lastUploadedImageUrl.isNotBlank()) "  تم رفع الصورة ✓" else "  اختيار ورفع صورة المنتج")
                        }
                        Button(
                            onClick = {
                                val price = prodPrice.toDoubleOrNull() ?: 0.0
                                if (prodName.isNotBlank() && price > 0) {
                                    vm.addProduct(
                                        nameAr = prodName.trim(),
                                        price = price,
                                        stock = prodStock.toIntOrNull() ?: 0,
                                        description = prodDesc.trim(),
                                        imageUrl = state.lastUploadedImageUrl,
                                    )
                                    prodName = ""
                                    prodPrice = ""
                                    prodDesc = ""
                                    showAddProduct = false
                                }
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("حفظ المنتج") }
                    }
                }
            }
        }
        if (state.products.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد منتجات بعد",
                    subtitle = "أضف منتجاتك وأسعارها وصورها ليتمكن العملاء من الطلب.",
                    icon = Icons.Rounded.Inventory2,
                )
            }
        } else {
            items(state.products, key = { it.id }) { prod ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (prod.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = prod.imageUrl,
                                contentDescription = prod.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.nameAr, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${GeoUtils.formatCurrency(prod.price)} • مخزون: ${prod.stock}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prod.isAvailable,
                            onCheckedChange = { vm.toggleProductAvailability(prod) },
                        )
                        IconButton(onClick = {
                            editPriceProduct = prod
                            editPriceValue = prod.price.toString()
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل السعر")
                        }
                        IconButton(onClick = { vm.deleteProduct(prod.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف المنتج", tint = WaselBrandColors.Danger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantReportsTab(
    state: MerchantUiState,
    onLogout: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("الطلبات المكتملة", "${state.report.deliveredOrders}", modifier = Modifier.weight(1f))
                MetricCard("إجمالي المبيعات", GeoUtils.formatCurrency(state.report.grossSales), modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("عمولات المنصة", GeoUtils.formatCurrency(state.report.totalCommission), WaselBrandColors.Warning, modifier = Modifier.weight(1f))
                MetricCard("صافي الأرباح", GeoUtils.formatCurrency(state.report.netEarnings), WaselBrandColors.Success, modifier = Modifier.weight(1f))
            }
        }
        item {
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.user?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                    Text(state.user?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج")
                Text("  تسجيل الخروج")
            }
        }
    }
}
