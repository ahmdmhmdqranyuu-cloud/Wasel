package com.aistudio.wasel.driver

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.analytics.RevenueMetric
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.LiveTrackingMapCard
import com.aistudio.wasel.core.ui.components.MetricCard
import com.aistudio.wasel.core.ui.components.RevenueBarChartCard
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
    val isOnline = profile?.availabilityStatus == "AVAILABLE"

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
                                    listOf(
                                        WaselBrandColors.BrandOrangeDeep,
                                        WaselBrandColors.BrandOrange,
                                        WaselBrandColors.BrandOrangeBright,
                                    ),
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
                                Text(
                                    profile?.name.orEmpty().ifBlank { state.user?.name.orEmpty() },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                                Text(
                                    "${profile?.vehicleType.orEmpty()} • ${profile?.vehiclePlate.orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                            StatusPill(profile?.approvalStatus ?: "PENDING")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isOnline) WaselBrandColors.Success else WaselBrandColors.Muted),
                            )
                            Text(
                                if (isOnline) "متصل ومتاح للطلبات" else "غير متصل",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Switch(
                            checked = isOnline,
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
                val distKm = GeoUtils.distanceKm(order.storeLat, order.storeLng, order.customerLat, order.customerLng)
                val etaMin = if (distKm > 0.0) GeoUtils.estimateEtaMinutes(distKm) else 0
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.storeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("طلب #${order.id}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = WaselBrandColors.DriverContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    "+${GeoUtils.formatCurrency(order.driverPayout)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WaselBrandColors.DriverPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (distKm > 0.0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Route,
                                    contentDescription = "المسافة المقدرة",
                                    tint = WaselBrandColors.DriverPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    "المسافة ~${String.format(java.util.Locale.US, "%.1f", distKm)} كم • ~$etaMin د",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WaselBrandColors.DriverPrimary,
                                )
                            }
                        }
                        Text("التوصيل إلى: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "التحصيل عند التسليم: ${GeoUtils.formatCurrency(order.total)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onClaimOrder(order.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("claim_order_${order.id}"),
                        ) { Text("قبول مهمة التوصيل") }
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
    arrivedOrderIds: Set<String> = emptySet(),
    onArrivedAtStore: (String) -> Unit = {},
    onPushLocation: (Double, Double, String) -> Unit,
    onPickup: (String) -> Unit,
    onOnTheWay: (String) -> Unit,
    onDeliver: (String) -> Unit,
) {
    val context = LocalContext.current
    var showMode by remember { mutableIntStateOf(0) } // 0 Active, 1 Completed
    val active = remember(orders) { orders.filter { it.status !in setOf("DELIVERED", "CANCELLED") } }
    val completed = remember(orders) { orders.filter { it.status == "DELIVERED" } }
    val shown = if (showMode == 0) active else completed

    var pendingLocOrderId by remember { mutableStateOf("") }
    var gpsFeedback by remember { mutableStateOf<String?>(null) }
    var confirmDeliverOrder by remember { mutableStateOf<OrderDto?>(null) }

    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        gpsFeedback = "تم إرسال إحداثياتك الحالية للعميل والمتجر."
                        onPushLocation(loc.latitude, loc.longitude, pendingLocOrderId)
                    } else {
                        gpsFeedback = "تعذر قراءة إشارة GPS الآن — تأكد من تفعيل الموقع."
                    }
                }
                .addOnFailureListener {
                    gpsFeedback = "حدث خطأ أثناء قراءة الموقع الحالي."
                }
        } else {
            gpsFeedback = "تم رفض إذن الموقع — فعّله لتحديث مسارك الحي."
        }
    }

    confirmDeliverOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeliverOrder = null },
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = WaselBrandColors.Success) },
            title = { Text("تأكيد تسليم الطلب #${target.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("العميل: ${target.customerName}")
                    Text("العنوان: ${target.deliveryAddress}")
                    Surface(
                        color = WaselBrandColors.DriverContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            "المبلغ المطلوب تحصيله نقداً: ${GeoUtils.formatCurrency(target.total)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = WaselBrandColors.DriverPrimary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeliver(target.id)
                        confirmDeliverOrder = null
                    },
                    modifier = Modifier.testTag("confirm_deliver_button"),
                ) { Text("تأكيد التسليم") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeliverOrder = null }) { Text("إلغاء") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showMode == 0,
                    onClick = { showMode = 0 },
                    label = { Text("النشطة (${active.size})") },
                    modifier = Modifier.testTag("driver_filter_active"),
                )
                FilterChip(
                    selected = showMode == 1,
                    onClick = { showMode = 1 },
                    label = { Text("المكتملة (${completed.size})") },
                    modifier = Modifier.testTag("driver_filter_completed"),
                )
            }
        }
        gpsFeedback?.let { msg ->
            item {
                Surface(
                    color = WaselBrandColors.DriverContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = WaselBrandColors.DriverPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (shown.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (showMode == 0) "لا توجد توصيلات نشطة" else "لا توجد توصيلات مكتملة بعد",
                    subtitle = "اقبل طلباً من تبويب الطلبات المتاحة لتبدأ التوصيل.",
                    icon = Icons.Rounded.DeliveryDining,
                )
            }
        } else {
            items(shown, key = { it.id }) { order ->
                val stepProgress = when (order.status) {
                    "DRIVER_ASSIGNED" -> 0.25f
                    "PICKED_UP" -> 0.55f
                    "ON_THE_WAY" -> 0.80f
                    "DELIVERED" -> 1.0f
                    else -> 0.1f
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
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
                        LinearProgressIndicator(
                            progress = { stepProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = WaselBrandColors.DriverPrimary,
                            trackColor = WaselBrandColors.DriverContainer,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            listOf("معيّن" to 0.25f, "استلام" to 0.55f, "بالطريق" to 0.80f, "تسليم" to 1.0f).forEach { (label, threshold) ->
                                val reached = stepProgress >= threshold
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reached) WaselBrandColors.DriverPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text("المتجر: ${order.storeName}", style = MaterialTheme.typography.bodyMedium)
                        Text("العميل: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                        Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (order.status != "DELIVERED") {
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
                                    Text(" GPS")
                                }
                                if (order.customerPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { GeoUtils.openDialer(context, order.customerPhone) },
                                        modifier = Modifier.testTag("call_customer_${order.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "اتصال بالعميل")
                                    }
                                }
                            }
                        }

                        when (order.status) {
                            "DRIVER_ASSIGNED" -> {
                                val arrived = order.id in arrivedOrderIds
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!arrived) {
                                        OutlinedButton(
                                            onClick = { onArrivedAtStore(order.id) },
                                            modifier = Modifier.fillMaxWidth().testTag("arrived_store_${order.id}"),
                                        ) { Text("تأكيد الوصول للمتجر") }
                                    } else {
                                        Surface(
                                            color = WaselBrandColors.SuccessContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                "تم إبلاغ المتجر والعميل بوصولك ✓",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = WaselBrandColors.Success,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onPickup(order.id) },
                                        modifier = Modifier.fillMaxWidth().testTag("pickup_order_${order.id}"),
                                    ) { Text("تأكيد الاستلام من المتجر") }
                                }
                            }
                            "PICKED_UP" -> Button(
                                onClick = { onOnTheWay(order.id) },
                                modifier = Modifier.fillMaxWidth().testTag("on_the_way_${order.id}"),
                            ) { Text("بدء التحرك للعميل") }
                            "ON_THE_WAY" -> Button(
                                onClick = { confirmDeliverOrder = order },
                                modifier = Modifier.fillMaxWidth().testTag("deliver_order_${order.id}"),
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
    onRequestPayout: (amount: Double, account: String, note: String) -> Unit = { _, _, _ -> },
    onLogout: () -> Unit,
) {
    val summary = state.earnings.summary
    var periodFilter by remember { mutableIntStateOf(0) } // 0 الكل, 1 اليوم, 2 الأسبوع, 3 الشهر
    var showPayoutDialog by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val filteredEntries = remember(state.earnings.entries, periodFilter) {
        when (periodFilter) {
            1 -> state.earnings.entries.filter { it.createdAt >= now - 86_400_000L }
            2 -> state.earnings.entries.filter { it.createdAt >= now - 7L * 86_400_000L }
            3 -> state.earnings.entries.filter { it.createdAt >= now - 30L * 86_400_000L }
            else -> state.earnings.entries
        }
    }
    val periodEarnings = remember(filteredEntries) { filteredEntries.sumOf { it.driverPayout } }
    val periodCollected = remember(filteredEntries) { filteredEntries.sumOf { it.totalCollected } }
    val pendingPayoutSum = remember(state.payouts) {
        state.payouts.filter { it.status in setOf("PENDING", "APPROVED") }.sumOf { it.amount }
    }
    val withdrawable = (summary.unsettledBalance - pendingPayoutSum).coerceAtLeast(0.0)

    val dailyPoints = remember(state.earnings.entries) {
        SalesAnalyticsEngine.computeDriverDailyEarnings(state.earnings.entries)
    }

    if (showPayoutDialog) {
        var amountText by remember { mutableStateOf(if (withdrawable > 0) String.format(java.util.Locale.US, "%.2f", withdrawable) else "") }
        var accountText by remember { mutableStateOf(state.profile?.payoutAccount.orEmpty()) }
        var noteText by remember { mutableStateOf("") }
        var localErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPayoutDialog = false },
            title = { Text("طلب سحب الأرباح", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "المتاح للسحب الآن: ${GeoUtils.formatCurrency(withdrawable)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = WaselBrandColors.BrandOrange,
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; localErr = null },
                        label = { Text("المبلغ المطلوب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payout_amount_input"),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = accountText,
                        onValueChange = { accountText = it; localErr = null },
                        label = { Text("حساب التحويل / المحفظة / IBAN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payout_account_input"),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("ملاحظات (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    localErr?.let {
                        Text(it, color = WaselBrandColors.Danger, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        when {
                            amt <= 0.0 -> localErr = "أدخل مبلغاً صحيحاً أكبر من صفر."
                            amt > withdrawable -> localErr = "المبلغ يتجاوز الرصيد المتاح للسحب."
                            accountText.trim().length < 4 -> localErr = "أدخل بيانات حساب التحويل أو المحفظة."
                            else -> {
                                onRequestPayout(amt, accountText.trim(), noteText.trim())
                                showPayoutDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("submit_payout_button"),
                ) { Text("إرسال الطلب") }
            },
            dismissButton = {
                TextButton(onClick = { showPayoutDialog = false }) { Text("إلغاء") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("الكل", "اليوم", "الأسبوع", "الشهر").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = periodFilter == idx,
                        onClick = { periodFilter = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("driver_earnings_period_$idx"),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("التوصيلات", "${filteredEntries.size}", modifier = Modifier.weight(1f))
                MetricCard("أرباح الفترة", GeoUtils.formatCurrency(periodEarnings), WaselBrandColors.Success, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("إجمالي التحصيل", GeoUtils.formatCurrency(periodCollected), WaselBrandColors.BrandOrange, modifier = Modifier.weight(1f))
                MetricCard("متاح للسحب", GeoUtils.formatCurrency(withdrawable), WaselBrandColors.Warning, modifier = Modifier.weight(1f))
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إجمالي المستحقات غير المسوّاة", style = MaterialTheme.typography.bodyMedium)
                        Text(GeoUtils.formatCurrency(summary.unsettledBalance), fontWeight = FontWeight.Bold)
                    }
                    if (pendingPayoutSum > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("طلبات سحب قيد المعالجة", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("-${GeoUtils.formatCurrency(pendingPayoutSum)}", color = WaselBrandColors.Warning, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = { showPayoutDialog = true },
                        enabled = withdrawable > 0.0,
                        modifier = Modifier.fillMaxWidth().testTag("open_payout_dialog_button"),
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                        Text("  طلب سحب الأرباح")
                    }
                }
            }
        }
        item {
            RevenueBarChartCard(
                title = "أرباح آخر 7 أيام",
                subtitle = "اضغط على أي يوم لعرض صافي أرباحك",
                points = dailyPoints,
                metric = RevenueMetric.NET,
                accentColor = WaselBrandColors.BrandOrange,
            )
        }
        if (state.payouts.isNotEmpty()) {
            item { Text("سجل التحويلات وطلبات السحب (${state.payouts.size})", style = MaterialTheme.typography.titleMedium) }
            items(state.payouts, key = { it.id }) { payout ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Text(payout.payoutAccount, style = MaterialTheme.typography.labelLarge)
                            if (payout.note.isNotBlank()) {
                                Text(payout.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                GeoUtils.payoutStatusLabelAr(payout.status),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (payout.status) {
                                    "PAID" -> WaselBrandColors.Success
                                    "REJECTED" -> WaselBrandColors.Danger
                                    else -> WaselBrandColors.Warning
                                },
                            )
                        }
                        Text(
                            GeoUtils.formatCurrency(payout.amount),
                            style = MaterialTheme.typography.titleMedium,
                            color = WaselBrandColors.BrandOrange,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
        item { Text("سجل التوصيلات (${filteredEntries.size})", style = MaterialTheme.typography.titleMedium) }
        if (filteredEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد أرباح مسجلة في هذه الفترة",
                    subtitle = "ستُضاف مستحقاتك تلقائياً بعد كل توصيلة مكتملة.",
                    icon = Icons.Rounded.AccountBalanceWallet,
                )
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("طلب #${entry.orderId}", style = MaterialTheme.typography.labelLarge)
                            Text("تحصيل: ${GeoUtils.formatCurrency(entry.totalCollected)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                color = if (entry.status == "SETTLED") WaselBrandColors.SuccessContainer else WaselBrandColors.WarningContainer,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    if (entry.status == "SETTLED") "مسوّى" else "مسجّل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.status == "SETTLED") WaselBrandColors.Success else WaselBrandColors.Warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text("+${GeoUtils.formatCurrency(entry.driverPayout)}", style = MaterialTheme.typography.titleMedium, color = WaselBrandColors.Success)
                    }
                }
            }
        }
        item {
            FirebaseSyncCard(role = "DRIVER")
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().testTag("driver_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج")
                Text("  تسجيل الخروج")
            }
        }
    }
}
