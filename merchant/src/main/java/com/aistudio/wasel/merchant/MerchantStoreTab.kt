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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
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
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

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

    var productSearch by remember { mutableStateOf("") }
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
                    label = { Text("السعر الجديد (ج.م)") },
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
    val filteredProducts = remember(state.products, productSearch) {
        val q = productSearch.trim()
        if (q.isEmpty()) state.products else state.products.filter { it.nameAr.contains(q, ignoreCase = true) || it.nameEn.contains(q, ignoreCase = true) }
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
                                    listOf(WaselBrandColors.MerchantPrimary, Color(0xFF3B82F6)),
                                ),
                            )
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(store.nameAr, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(store.address, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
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
                        OutlinedButton(onClick = { vm.updateStoreStatus(store.id, store.isOpen, hoursDraft) }) {
                            Text("حفظ ساعات العمل")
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(prod.nameAr, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(GeoUtils.formatCurrency(prod.price), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                if (prod.stock <= 5) {
                                    Surface(color = Color(0xFFFFF4E5), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "مخزون منخفض (${prod.stock})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WaselBrandColors.Warning,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                } else {
                                    Text("مخزون: ${prod.stock}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Switch(checked = prod.isAvailable, onCheckedChange = { vm.toggleProductAvailability(prod) })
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
