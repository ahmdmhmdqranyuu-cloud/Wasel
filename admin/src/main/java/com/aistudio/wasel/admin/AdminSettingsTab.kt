package com.aistudio.wasel.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import com.aistudio.wasel.core.model.UpdateSettingsRequest
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun AdminSettingsTab(
    state: AdminUiState,
    onSaveSettings: (UpdateSettingsRequest) -> Unit,
    onUpsertCoupon: (code: String, pct: Double, maxDiscount: Double, minOrder: Double) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onUpsertZone: (nameAr: String, city: String, fee: Double, payout: Double, estMin: Int) -> Unit,
    onLogout: () -> Unit,
) {
    val s = state.settings
    var brandName by remember(s.updatedAt, s.brandName) { mutableStateOf(s.brandName) }
    var primaryHex by remember(s.updatedAt, s.primaryHex) { mutableStateOf(s.primaryHex) }
    var commPct by remember(s.updatedAt, s.defaultCommissionPercent) { mutableStateOf(s.defaultCommissionPercent.toString()) }
    var deliveryFee by remember(s.updatedAt, s.defaultDeliveryFee) { mutableStateOf(s.defaultDeliveryFee.toString()) }
    var driverPayout by remember(s.updatedAt, s.defaultDriverPayout) { mutableStateOf(s.defaultDriverPayout.toString()) }
    var supportPhone by remember(s.updatedAt, s.supportPhone) { mutableStateOf(s.supportPhone) }
    var cancelPolicy by remember(s.updatedAt, s.cancellationPolicy) { mutableStateOf(s.cancellationPolicy) }

    var couponCode by remember { mutableStateOf("") }
    var couponPct by remember { mutableStateOf("10") }
    var couponMax by remember { mutableStateOf("25") }
    var couponMin by remember { mutableStateOf("50") }

    var zoneName by remember { mutableStateOf("") }
    var zoneCity by remember { mutableStateOf("") }
    var zoneFee by remember { mutableStateOf("25") }
    var zonePayout by remember { mutableStateOf("18") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الهوية والإعدادات العامة والعمولات", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("اسم العلامة التجارية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("اللون الأساسي (#RRGGBB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commPct,
                            onValueChange = { commPct = it },
                            label = { Text("العمولة %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = deliveryFee,
                            onValueChange = { deliveryFee = it },
                            label = { Text("التوصيل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = driverPayout,
                            onValueChange = { driverPayout = it },
                            label = { Text("المندوب") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("هاتف الدعم الفني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cancelPolicy, onValueChange = { cancelPolicy = it }, label = { Text("سياسة الإلغاء") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveSettings(
                                UpdateSettingsRequest(
                                    brandName = brandName.trim().ifBlank { null },
                                    primaryHex = primaryHex.trim().ifBlank { null },
                                    defaultCommissionPercent = commPct.toDoubleOrNull(),
                                    defaultDeliveryFee = deliveryFee.toDoubleOrNull(),
                                    defaultDriverPayout = driverPayout.toDoubleOrNull(),
                                    supportPhone = supportPhone.trim(),
                                    cancellationPolicy = cancelPolicy.trim(),
                                ),
                            )
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_save_settings_button"),
                    ) {
                        Text("حفظ الإعدادات العامة")
                    }
                }
            }
        }

        item {
            Card(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("كوبونات الخصم", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = couponCode, onValueChange = { couponCode = it }, label = { Text("الكود") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = couponPct, onValueChange = { couponPct = it }, label = { Text("الخصم %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = couponMax, onValueChange = { couponMax = it }, label = { Text("أقصى خصم") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = couponMin, onValueChange = { couponMin = it }, label = { Text("حد أدنى") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val pct = couponPct.toDoubleOrNull() ?: return@Button
                            onUpsertCoupon(couponCode, pct, couponMax.toDoubleOrNull() ?: 0.0, couponMin.toDoubleOrNull() ?: 0.0)
                            couponCode = ""
                        },
                        enabled = couponCode.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_add_coupon_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("  إضافة كوبون")
                    }
                }
            }
        }

        items(state.coupons, key = { it.code }) { c ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(c.code, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "خصم ${c.discountPercent}% • أقصى ${GeoUtils.formatCurrency(c.maxDiscount)} • حد أدنى ${GeoUtils.formatCurrency(c.minOrder)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onDeleteCoupon(c.code) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف الكوبون", tint = WaselBrandColors.Danger)
                    }
                }
            }
        }

        item {
            Card(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مناطق التوصيل (${state.zones.size})", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = zoneName, onValueChange = { zoneName = it }, label = { Text("اسم المنطقة") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = zoneCity, onValueChange = { zoneCity = it }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = zoneFee, onValueChange = { zoneFee = it }, label = { Text("رسوم التوصيل") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = zonePayout, onValueChange = { zonePayout = it }, label = { Text("أجر المندوب") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onUpsertZone(zoneName, zoneCity, zoneFee.toDoubleOrNull() ?: 20.0, zonePayout.toDoubleOrNull() ?: 15.0, 35)
                            zoneName = ""
                            zoneCity = ""
                        },
                        enabled = zoneName.isNotBlank() && zoneCity.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_add_zone_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("  إضافة منطقة")
                    }
                }
            }
        }

        items(state.zones, key = { it.id }) { z ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${z.nameAr} — ${z.city}", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "${GeoUtils.formatCurrency(z.deliveryFee)} (مندوب ${GeoUtils.formatCurrency(z.driverPayout)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            FirebaseSyncCard(role = "ADMIN")
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج")
                Text("  تسجيل الخروج")
            }
        }
    }
}
