package com.aistudio.wasel.driver

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.LiveTrackingMapCard
import com.aistudio.wasel.core.ui.components.MetricCard
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils
import com.google.android.gms.location.LocationServices

@Composable
fun DriverAvailableTab(
    state: DriverUiState,
    onToggleAvailability: (Boolean) -> Unit,
    onClaimOrder: (String) -> Unit,
) {
    val profile = state.profile
    val approved = profile?.approvalStatus == "APPROVED"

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
                            Text(profile?.name.orEmpty().ifBlank { state.user?.name.orEmpty() }, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${profile?.vehicleType.orEmpty()} • ${profile?.vehiclePlate.orEmpty()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(profile?.approvalStatus ?: "PENDING")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (profile?.availabilityStatus == "AVAILABLE") "متاح لاستقبال الطلبات" else "غير متصل")
                        Switch(
                            checked = profile?.availabilityStatus == "AVAILABLE",
                            enabled = approved,
                            onCheckedChange = onToggleAvailability,
                            modifier = Modifier.testTag("driver_availability_switch"),
                        )
                    }
                }
            }
        }
        if (!approved) {
            item {
                EmptyStateCard(
                    title = "حسابك قيد المراجعة",
                    subtitle = "ستظهر الطلبات المتاحة للتوصيل فور اعتماد حسابك من الإدارة.",
                    icon = Icons.Rounded.DeliveryDining,
                )
            }
        } else if (state.availableOrders.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد طلبات متاحة حالياً",
                    subtitle = "عندما يجهز متجر طلباً سيظهر هنا فوراً للقبول.",
                    icon = Icons.Rounded.LocalShipping,
                )
            }
        } else {
            items(state.availableOrders, key = { it.id }) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(order.storeName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                GeoUtils.formatCurrency(order.driverPayout),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text("التوصيل إلى: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)
                        Text("التحصيل عند التسليم: ${GeoUtils.formatCurrency(order.total)}", style = MaterialTheme.typography.labelMedium)
                        Button(
                            onClick = { onClaimOrder(order.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("claim_order_${order.id}"),
                        ) {
                            Text("قبول مهمة التوصيل")
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DriverActiveTab(
    orders: List<OrderDto>,
    onPushLocation: (Double, Double, String) -> Unit,
    onPickup: (String) -> Unit,
    onOnTheWay: (String) -> Unit,
    onDeliver: (String) -> Unit,
) {
    val context = LocalContext.current
    val active = orders.filter { it.status !in setOf("DELIVERED", "CANCELLED") }

    var pendingLocOrderId by remember { mutableStateOf("") }
    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        onPushLocation(loc.latitude, loc.longitude, pendingLocOrderId)
                    }
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (active.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد توصيلات نشطة",
                    subtitle = "اقبل طلباً من تبويب الطلبات المتاحة لتبدأ التوصيل.",
                    icon = Icons.Rounded.DeliveryDining,
                )
            }
        } else {
            items(active, key = { it.id }) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("#${order.id}", style = MaterialTheme.typography.titleMedium)
                            StatusPill(order.status)
                        }
                        Text("المتجر: ${order.storeName}", style = MaterialTheme.typography.bodyMedium)
                        Text("العميل: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                        Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        LiveTrackingMapCard(
                            storeLat = order.storeLat,
                            storeLng = order.storeLng,
                            customerLat = order.customerLat,
                            customerLng = order.customerLng,
                            driverLat = order.driverLat,
                            driverLng = order.driverLng,
                            storeLabel = order.storeName,
                            customerLabel = order.deliveryAddress,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val goToStore = order.status == "DRIVER_ASSIGNED"
                                    val lat = if (goToStore) order.storeLat else order.customerLat
                                    val lng = if (goToStore) order.storeLng else order.customerLng
                                    val label = if (goToStore) order.storeName else order.deliveryAddress
                                    GeoUtils.openExternalNavigation(context, lat, lng, label)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Navigation, contentDescription = "ملاحة")
                                Text(" ملاحة")
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingLocOrderId = order.id
                                    locLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("push_gps_${order.id}"),
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "تحديث موقعي")
                                Text(" تحديث GPS")
                            }
                        }

                        when (order.status) {
                            "DRIVER_ASSIGNED" -> Button(
                                onClick = { onPickup(order.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pickup_order_${order.id}"),
                            ) { Text("تأكيد الاستلام من المتجر") }
                            "PICKED_UP" -> Button(
                                onClick = { onOnTheWay(order.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("on_the_way_${order.id}"),
                            ) { Text("بدء التحرك للعميل") }
                            "ON_THE_WAY" -> Button(
                                onClick = { onDeliver(order.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("deliver_order_${order.id}"),
                            ) { Text("تأكيد التسليم وتحصيل ${GeoUtils.formatCurrency(order.total)}") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverEarningsTab(
    state: DriverUiState,
    onLogout: () -> Unit,
) {
    val summary = state.earnings.summary
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("التوصيلات", "${summary.completedDeliveries}", modifier = Modifier.weight(1f))
                MetricCard("إجمالي الأرباح", GeoUtils.formatCurrency(summary.totalEarnings), WaselBrandColors.Success, modifier = Modifier.weight(1f))
            }
        }
        item {
            MetricCard(
                "الرصيد غير المسوّى",
                GeoUtils.formatCurrency(summary.unsettledBalance),
                WaselBrandColors.Warning,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text("سجل التوصيلات", style = MaterialTheme.typography.titleMedium)
        }
        if (state.earnings.entries.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد أرباح مسجلة بعد",
                    subtitle = "ستُضاف مستحقاتك تلقائياً بعد كل توصيلة مكتملة.",
                    icon = Icons.Rounded.AccountBalanceWallet,
                )
            }
        } else {
            items(state.earnings.entries, key = { it.id }) { entry ->
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("طلب #${entry.orderId}", style = MaterialTheme.typography.labelLarge)
                            Text("تحصيل: ${GeoUtils.formatCurrency(entry.totalCollected)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "+${GeoUtils.formatCurrency(entry.driverPayout)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WaselBrandColors.Success,
                        )
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("driver_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج")
                Text("  تسجيل الخروج")
            }
        }
    }
}
