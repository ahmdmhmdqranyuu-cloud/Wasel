package com.aistudio.wasel.merchant

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.MetricCard
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun MerchantStoreAndProductsTab(
    state: MerchantUiState,
    vm: MerchantViewModel,
    initialShowAdd: Boolean = false,
    initialFilter: String = "ALL",
    onConsumedInitialTrigger: () -> Unit = {},
) {
    val store = state.selectedStore
    var showCreateStore by remember { mutableStateOf(false) }
    var showEditStoreProfile by remember { mutableStateOf(false) }
    var storeName by remember { mutableStateOf("") }
    var storeAddress by remember { mutableStateOf("") }
    var storePhone by remember { mutableStateOf("") }
    var storeHours by remember { mutableStateOf("09:00 - 23:00") }

    var productSearch by remember { mutableStateOf("") }
    var inventoryFilter by remember { mutableStateOf(initialFilter) }
    var showAddProduct by remember { mutableStateOf(initialShowAdd) }
    LaunchedEffect(initialShowAdd, initialFilter) {
        if (initialShowAdd) showAddProduct = true
        if (initialFilter != "ALL") inventoryFilter = initialFilter
        if (initialShowAdd || initialFilter != "ALL") onConsumedInitialTrigger()
    }
    var prodName by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodOriginalPrice by remember { mutableStateOf("") }
    var prodStock by remember { mutableStateOf("10") }
    var prodDesc by remember { mutableStateOf("") }

    var editingProduct by remember { mutableStateOf<ProductDto?>(null) }
    var editName by remember { mutableStateOf("") }
    var editPriceValue by remember { mutableStateOf("") }
    var editOriginalPriceValue by remember { mutableStateOf("") }
    var editStockValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ProductDto?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) vm.uploadProductImage(uri)
    }

    editingProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text("تعديل المنتج والمخزون") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("اسم المنتج") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editPriceValue,
                            onValueChange = { editPriceValue = it },
                            label = { Text("السعر (ج.م)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editOriginalPriceValue,
                            onValueChange = { editOriginalPriceValue = it },
                            label = { Text("قبل الخصم") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = editStockValue,
                        onValueChange = { editStockValue = it.filter(Char::isDigit) },
                        label = { Text("الكمية في المخزون") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "تغيير الصورة")
                        Text(if (state.lastUploadedImageUrl.isNotBlank()) "  تم رفع صورة جديدة ✓" else "  تغيير صورة المنتج")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = editPriceValue.toDoubleOrNull()
                        val orig = editOriginalPriceValue.toDoubleOrNull() ?: 0.0
                        val st = editStockValue.toIntOrNull() ?: target.stock
                        if (p != null && p > 0) {
                            vm.updateProduct(target.id, editName, p, orig, st, state.lastUploadedImageUrl.ifBlank { null })
                            editingProduct = null
                        }
                    },
                    modifier = Modifier.testTag("save_product_edit_button"),
                ) { Text("حفظ التعديلات") }
            },
            dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("إلغاء") } },
        )
    }

    if (showEditStoreProfile && store != null) {
        var sName by remember(store.id) { mutableStateOf(store.nameAr) }
        var sDesc by remember(store.id) { mutableStateOf(store.descriptionAr) }
        var sPhone by remember(store.id) { mutableStateOf(store.phone) }
        var sHours by remember(store.id) { mutableStateOf(store.openHours) }
        AlertDialog(
            onDismissRequest = { showEditStoreProfile = false },
            title = { Text("تعديل بيانات المتجر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("اسم المتجر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sDesc, onValueChange = { sDesc = it }, label = { Text("وصف النشاط") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("رقم هاتف المتجر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sHours, onValueChange = { sHours = it }, label = { Text("ساعات العمل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateStoreProfile(store.id, sName, sDesc, sPhone, sHours, store.isOpen)
                        showEditStoreProfile = false
                    },
                    modifier = Modifier.testTag("save_store_profile_button"),
                ) { Text("حفظ البيانات") }
            },
            dismissButton = { TextButton(onClick = { showEditStoreProfile = false }) { Text("إلغاء") } },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف المنتج؟") },
            text = { Text("سيتم حذف «${target.nameAr}» نهائياً من قائمة متجرك.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteProduct(target.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_product_button"),
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } },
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
            item { OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("اسم المتجر أو المطعم") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = storeAddress, onValueChange = { storeAddress = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = storePhone, onValueChange = { storePhone = it }, label = { Text("هاتف المتجر") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = storeHours, onValueChange = { storeHours = it }, label = { Text("ساعات العمل") }, modifier = Modifier.fillMaxWidth()) }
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
    val lowStockCount = remember(state.products) { state.products.count { it.stock <= 5 } }
    val availableCount = remember(state.products) { state.products.count { it.isAvailable } }
    val filteredProducts = remember(state.products, productSearch, inventoryFilter) {
        val q = productSearch.trim()
        state.products.filter { p ->
            val matchQ = q.isEmpty() || p.nameAr.contains(q, ignoreCase = true) || p.nameEn.contains(q, ignoreCase = true)
            val matchFilter = when (inventoryFilter) {
                "AVAILABLE" -> p.isAvailable
                "UNAVAILABLE" -> !p.isAvailable
                "LOW" -> p.stock <= 5
                else -> true
            }
            matchQ && matchFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                                ),
                            )
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(store.nameAr, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text(store.address, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                            }
                            StatusPill(store.status)
                        }
                    }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (store.isOpen) "مفتوح لاستقبال الطلبات" else "مغلق حالياً", fontWeight = FontWeight.SemiBold)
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.updateStoreStatus(store.id, store.isOpen, hoursDraft) }) {
                                Text("حفظ الساعات")
                            }
                            OutlinedButton(
                                onClick = { showEditStoreProfile = true },
                                modifier = Modifier.testTag("edit_store_profile_button"),
                            ) {
                                Text("تعديل بيانات المتجر")
                            }
                        }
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
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("المنتجات", "${state.products.size}", WaselBrandColors.MerchantPrimary, modifier = Modifier.weight(1f))
                MetricCard("متاح", "$availableCount", WaselBrandColors.Success, modifier = Modifier.weight(1f))
                MetricCard("منخفض", "$lowStockCount", WaselBrandColors.Warning, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedTextField(
                value = productSearch,
                onValueChange = { productSearch = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث في المنتجات") },
                placeholder = { Text("ابحث في منتجاتك...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_product_search"),
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("ALL" to "الكل", "AVAILABLE" to "متاح", "UNAVAILABLE" to "مخفي", "LOW" to "مخزون منخفض").forEach { (key, label) ->
                    FilterChip(
                        selected = inventoryFilter == key,
                        onClick = { inventoryFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("inventory_filter_$key"),
                    )
                }
            }
        }
        if (showAddProduct) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("اسم المنتج") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = prodPrice,
                                onValueChange = { prodPrice = it },
                                label = { Text("السعر") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = prodOriginalPrice,
                                onValueChange = { prodOriginalPrice = it },
                                label = { Text("قبل الخصم") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = prodStock,
                                onValueChange = { prodStock = it.filter(Char::isDigit) },
                                label = { Text("المخزون") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(value = prodDesc, onValueChange = { prodDesc = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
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
                                        originalPrice = prodOriginalPrice.toDoubleOrNull() ?: 0.0,
                                        stock = prodStock.toIntOrNull() ?: 0,
                                        description = prodDesc.trim(),
                                        imageUrl = state.lastUploadedImageUrl,
                                    )
                                    prodName = ""
                                    prodPrice = ""
                                    prodOriginalPrice = ""
                                    prodDesc = ""
                                    showAddProduct = false
                                }
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().testTag("save_new_product_button"),
                        ) { Text("حفظ المنتج") }
                    }
                }
            }
        }
        if (filteredProducts.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد منتجات مطابقة",
                    subtitle = "أضف منتجاتك وأسعارها وصورها ليتمكن العملاء من الطلب.",
                    icon = Icons.Rounded.Inventory2,
                )
            }
        } else {
            items(filteredProducts, key = { it.id }) { prod ->
                val discountPct = if (prod.originalPrice > prod.price && prod.originalPrice > 0.0) {
                    (((prod.originalPrice - prod.price) / prod.originalPrice) * 100.0).toInt()
                } else 0
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (prod.stock <= 5) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(prod.nameAr, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                                    if (discountPct > 0) {
                                        Surface(color = Color(0xFFDC2626), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "خصم $discountPct%",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(GeoUtils.formatCurrency(prod.price), style = MaterialTheme.typography.labelLarge, color = WaselBrandColors.BrandOrange)
                                    if (prod.originalPrice > prod.price) {
                                        Text(
                                            GeoUtils.formatCurrency(prod.originalPrice),
                                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Switch(checked = prod.isAvailable, onCheckedChange = { vm.toggleProductAvailability(prod) })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("المخزون:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                IconButton(
                                    onClick = { vm.adjustProductStock(prod, -1) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("stock_dec_${prod.id}"),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "إنقاص المخزون", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    "${prod.stock}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (prod.stock <= 5) WaselBrandColors.Warning else WaselBrandColors.Ink,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                IconButton(
                                    onClick = { vm.adjustProductStock(prod, 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("stock_inc_${prod.id}"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "زيادة المخزون", modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingProduct = prod
                                        editName = prod.nameAr
                                        editPriceValue = prod.price.toString()
                                        editOriginalPriceValue = if (prod.originalPrice > 0) prod.originalPrice.toString() else ""
                                        editStockValue = prod.stock.toString()
                                    },
                                    modifier = Modifier.testTag("edit_product_${prod.id}"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل المنتج والمخزون", tint = WaselBrandColors.BrandOrange)
                                }
                                IconButton(
                                    onClick = { deleteTarget = prod },
                                    modifier = Modifier.testTag("delete_product_${prod.id}"),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف المنتج", tint = WaselBrandColors.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
