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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountingEngine
import com.example.data.ApprovalStatus
import com.example.data.DeliveryZone
import com.example.data.DispatchEngine
import com.example.data.DriverAvailability
import com.example.data.DriverProfile
import com.example.data.LocationHelper
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.ui.components.DeliveryRouteCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PhotoUploadButton
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselEmerald
import kotlinx.coroutines.launch

@Composable
fun DriverDashboardScreen(
    driver: DriverProfile?,
    availableOrders: List<MarketplaceOrder>,
    assignedOrders: List<MarketplaceOrder>,
    zones: List<DeliveryZone>,
    workerBaseUrl: String,
    onBack: () -> Unit,
    onRegisterDriver: (name: String, phone: String, address: String, vehicle: String, plate: String, payout: String, zoneId: String, docUrl: String) -> Unit,
    onSetAvailability: (DriverAvailability, Double?, Double?) -> Unit,
    onClaimOrder: (String) -> Unit,
    onDeclineOrder: (MarketplaceOrder, String) -> Unit,
    onProgressOrder: (MarketplaceOrder, OrderStatus, Boolean) -> Unit,
    onMessage: (String) -> Unit,
    showBackButton: Boolean = true,
    onOpenTrackingMap: ((MarketplaceOrder) -> Unit)? = null,
) {
    if (showBackButton) BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) } // 0 Available, 1 Active/Assigned, 2 Earnings

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            scope.launch {
                LocationHelper.getCurrentLocation(context).onSuccess { (lat, lng) ->
                    onSetAvailability(DriverAvailability.AVAILABLE, lat, lng)
                }.onFailure {
                    onSetAvailability(DriverAvailability.AVAILABLE, null, null)
                }
            }
        } else {
            onSetAvailability(DriverAvailability.AVAILABLE, null, null)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            }
            Text(s.driverPortal, style = MaterialTheme.typography.headlineMedium)
        }

        if (driver == null) {
            var name by remember { mutableStateOf("") }
            var phone by remember { mutableStateOf("") }
            var address by remember { mutableStateOf("") }
            var vehicle by remember { mutableStateOf("MOTORCYCLE") }
            var plate by remember { mutableStateOf("") }
            var payout by remember { mutableStateOf("") }
            var docUrl by remember { mutableStateOf("") }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("التسجيل كمندوب توصيل", style = MaterialTheme.typography.titleLarge)
                    Text("لن يتم تفعيل حسابك قبل مراجعة وموافقة الإدارة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("نوع المركبة (MOTORCYCLE / CAR / BIKE)") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text("رقم المركبة (اختياري)") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = payout, onValueChange = { payout = it }, label = { Text("حساب المحفظة / البنك للمستحقات") }, modifier = Modifier.fillMaxWidth()) }
                item { PhotoUploadButton(workerBaseUrl, if (docUrl.isBlank()) "رفع المستند / الرخصة" else "تم الرفع ✓", { docUrl = it }, onMessage) }
                item {
                    Button(
                        onClick = {
                            if (name.isNotBlank() && phone.length >= 5) {
                                onRegisterDriver(name, phone, address, vehicle, plate, payout, zones.firstOrNull()?.id.orEmpty(), docUrl)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text("إرسال طلب الانضمام") }
                }
            }
            return@Column
        }

        val isApproved = driver.approvalStatus == ApprovalStatus.APPROVED.name
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(driver.name, style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        text = "${driver.approvalStatus} · ${driver.availabilityStatus}",
                        containerColor = if (isApproved) WaselEmerald.copy(alpha = 0.14f) else WaselAmber.copy(alpha = 0.2f),
                        contentColor = if (isApproved) WaselEmerald else Color(0xFF92400E),
                    )
                }
                if (isApproved) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
                            colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("بدء العمل")
                        }
                        OutlinedButton(
                            onClick = { onSetAvailability(DriverAvailability.OFFLINE, null, null) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("إيقاف العمل") }
                    }
                }
            }
        }

        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("متاحة (${availableOrders.size})") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("طلباتي (${assignedOrders.size})") })
            FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("الأرباح") })
        }

        when (tab) {
            0 -> if (availableOrders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.DeliveryDining,
                    title = if (s.isRtl) "لا توجد طلبات متاحة للتوصيل حالياً" else "No available orders right now",
                    subtitle = if (s.isRtl) "جهّز طلباً من لوحة البائع واضغط إرسال للدليفري ليظهر هنا" else "Send a prepared order from Vendor Dashboard to deliver it",
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(availableOrders, key = { it.id }) { order ->
                        val distKm = DispatchEngine.haversineKm(driver.lastLat, driver.lastLng, order.storeLat, order.storeLng)
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${order.id} · ${order.storeName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill("متاح", WaselEmerald.copy(alpha = 0.14f), WaselEmerald)
                                }
                                Text(
                                    "التوصيل إلى: ${order.deliveryAddress.ifBlank { "العميل" }} (${order.customerName})",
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
                                    "أجرة التوصيل: ${AccountingEngine.formatMoney(order.driverPayout, s.isRtl)} · الإجمالي: ${AccountingEngine.formatMoney(order.total, s.isRtl)}${if (distKm > 0) " · ${distKm} كم" else ""}",
                                    color = WaselEmerald,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Button(
                                    onClick = {
                                        onClaimOrder(order.id)
                                        tab = 1
                                    },
                                    enabled = isApproved,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_order_${order.id}"),
                                ) { Text("قبول التوصيل") }
                            }
                        }
                    }
                }
            }
            1 -> if (assignedOrders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.DeliveryDining,
                    title = if (s.isRtl) "لا توجد طلبات مسندة إليك حالياً" else "No active deliveries",
                    subtitle = if (s.isRtl) "اقبل طلباً من تبويب «متاحة» لتتبع مساره وتحديث حالته" else "Accept an order from Available tab to start delivery",
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(assignedOrders, key = { it.id }) { order ->
                        val status = order.parsedStatus()
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${order.id.take(8)} · ${order.storeName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OrderStatusPill(status)
                                }
                                Text(
                                    "العميل: ${order.customerName}${if (order.customerPhone.isNotBlank()) " · ${order.customerPhone}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
                                    if (onOpenTrackingMap != null) {
                                        OutlinedButton(
                                            onClick = { onOpenTrackingMap(order) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Map, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (s.isRtl) "فتح الخريطة التفاعلية" else "Open Live Map")
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    when (status) {
                                        OrderStatus.DRIVER_ASSIGNED -> {
                                            Button(
                                                onClick = { onProgressOrder(order, OrderStatus.PICKED_UP, false) },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) { Text("تم الاستلام من المتجر") }
                                            OutlinedButton(
                                                onClick = { onDeclineOrder(order, "اعتذار المندوب") },
                                                modifier = Modifier.height(48.dp),
                                            ) { Text("اعتذار") }
                                        }
                                        OrderStatus.PICKED_UP -> Button(
                                            onClick = { onProgressOrder(order, OrderStatus.ON_THE_WAY, false) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) { Text("في الطريق للعميل") }
                                        OrderStatus.ON_THE_WAY -> Button(
                                            onClick = { onProgressOrder(order, OrderStatus.DELIVERED, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("deliver_order_${order.id}"),
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("تم التوصيل")
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("إجمالي التوصيلات: ${driver.completedDeliveries}", style = MaterialTheme.typography.titleMedium)
                        Text("إجمالي الأرباح: ${AccountingEngine.formatMoney(driver.totalEarnings, s.isRtl)}", style = MaterialTheme.typography.titleLarge, color = WaselEmerald)
                        Text("المستحقات غير المسوّاة: ${AccountingEngine.formatMoney(driver.unsettledBalance, s.isRtl)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
