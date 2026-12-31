package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountingEngine
import com.example.data.AppConfig
import com.example.data.ApprovalStatus
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.DeliveryType
import com.example.data.DeliveryZone
import com.example.data.DispatchEngine
import com.example.data.DriverPresence
import com.example.data.DriverProfile
import com.example.data.LedgerEntry
import com.example.data.MarketplaceOrder
import com.example.data.Store
import com.example.data.StoreStatus
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.data.enumFromName
import com.example.notifications.NotificationHelper
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselCrimson
import com.example.ui.theme.WaselEmerald

@Composable
fun AdminDashboardScreen(
    config: AppConfig,
    stores: List<Store>,
    drivers: List<DriverProfile>,
    driverPresence: List<DriverPresence>,
    orders: List<MarketplaceOrder>,
    categories: List<Category>,
    coupons: List<Coupon>,
    zones: List<DeliveryZone>,
    ledger: List<LedgerEntry>,
    tickets: List<SupportTicket>,
    onBack: () -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onSeedCategories: () -> Unit,
    onUpdateStore: (String, StoreStatus, Boolean, DeliveryType) -> Unit,
    onUpdateDriver: (String, ApprovalStatus) -> Unit,
    onSettleDriver: (DriverProfile) -> Unit,
    onAssignDriver: (orderId: String, driverId: String) -> Unit,
    onSaveCoupon: (code: String, pct: Double, max: Double, min: Double, active: Boolean) -> Unit,
    onSaveZone: (name: String, city: String, fee: Double, payout: Double, eta: Long) -> Unit,
    onReplyTicket: (String, TicketStatus, String) -> Unit,
    onSettleLedger: (String) -> Unit,
    // Extended comprehensive admin callbacks (defaulted so existing callers stay compatible)
    users: List<UserProfile> = emptyList(),
    fcmToken: String = "",
    notifyVendor: Boolean = true,
    notifyDriver: Boolean = true,
    notifyCustomer: Boolean = true,
    onUpdateStoreCommission: (storeId: String, commissionPercent: Double) -> Unit = { _, _ -> },
    onUpdateUserRole: (userId: String, role: String) -> Unit = { _, _ -> },
    onToggleUserSuspended: (userId: String, suspended: Boolean) -> Unit = { _, _ -> },
    onToggleTopicNotification: (role: String, enabled: Boolean) -> Unit = { _, _ -> },
    onSendPushNotification: (role: String, title: String, body: String) -> Unit = { _, _, _ -> },
    onTrackOrderOnMap: (MarketplaceOrder) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val tabs = listOf(
        "ملخص",
        "المتاجر",
        "العمولات",
        "المستخدمين",
        "السائقين",
        "الطلبات",
        "الإشعارات",
        "الإعدادات",
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var commissionDialogStore by remember { mutableStateOf<Store?>(null) }

    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val totalGrossSales = orders.sumOf { it.subtotal }
    val totalPlatformCommission = ledger.sumOf { it.commissionAmount }
        .takeIf { it > 0.0 } ?: orders.sumOf { it.commissionAmount }
    val totalVendorNet = orders.sumOf { it.vendorNet }
    val totalDriverUnsettled = drivers.sumOf { it.unsettledBalance }
    val activeOrdersCount = orders.count { !it.parsedStatus().isTerminal() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.adminPortal, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${config.brandName} · عمولة المنصة ${config.commissionPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        text = "$activeOrdersCount نشط",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tabs.indices.toList()) { i ->
                        FilterChip(
                            selected = selectedTab == i,
                            onClick = { selectedTab = i },
                            modifier = Modifier.testTag("admin_tab_$i"),
                            label = { Text(tabs[i]) },
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                0 -> { // Overview KPIs + Store Revenue Chart
                    item {
                        KpiRow(
                            labelA = "المتاجر المعتمدة",
                            valA = "${stores.count { it.status == StoreStatus.APPROVED.name }} / ${stores.size}",
                            labelB = "السائقين النشطين",
                            valB = "${drivers.count { it.approvalStatus == ApprovalStatus.APPROVED.name }}",
                        )
                    }
                    item {
                        KpiRow(
                            labelA = "إجمالي المستخدمين",
                            valA = "${users.size.coerceAtLeast(1)}",
                            labelB = "الطلبات النشطة",
                            valB = "$activeOrdersCount / ${orders.size}",
                        )
                    }
                    item {
                        KpiRow(
                            labelA = "إجمالي المبيعات",
                            valA = AccountingEngine.formatMoney(totalGrossSales, s.isRtl),
                            labelB = "عمولة المنصة",
                            valB = AccountingEngine.formatMoney(totalPlatformCommission, s.isRtl),
                        )
                    }
                    item {
                        StoreRevenueChartCard(stores = stores, orders = orders)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("إدارة المتاجر") }
                            OutlinedButton(
                                onClick = { selectedTab = 2 },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("تعديل العمولات") }
                        }
                    }
                    item {
                        Button(
                            onClick = onSeedCategories,
                            colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("تفعيل الـ 21 قسماً تجارياً الافتراضية")
                        }
                    }
                }

                1 -> { // Stores Management
                    item {
                        Text(
                            "التحكم في المتاجر (${stores.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(stores, key = { it.id }) { store ->
                        val deliveryType = enumFromName(store.deliveryType, DeliveryType.PLATFORM)
                        val storeStatus = enumFromName(store.status, StoreStatus.APPROVED)
                        val storeOrders = orders.filter { it.storeId == store.id }
                        val storeSales = storeOrders.sumOf { it.subtotal }
                        val effComm = store.effectiveCommission(config.commissionPercent)
                        val isCustomComm = store.commissionPercent >= 0.0

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            shadowElevation = 1.dp,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Column {
                                            Text(store.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${store.address} · مبيعات: ${AccountingEngine.formatMoney(storeSales, s.isRtl)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = when (storeStatus) {
                                            StoreStatus.APPROVED -> "معتمد"
                                            StoreStatus.SUSPENDED -> "موقوف"
                                            StoreStatus.PENDING -> "قيد المراجعة"
                                        },
                                        containerColor = when (storeStatus) {
                                            StoreStatus.APPROVED -> WaselEmerald.copy(alpha = 0.14f)
                                            StoreStatus.SUSPENDED -> WaselCrimson.copy(alpha = 0.14f)
                                            StoreStatus.PENDING -> WaselAmber.copy(alpha = 0.2f)
                                        },
                                        contentColor = when (storeStatus) {
                                            StoreStatus.APPROVED -> WaselEmerald
                                            StoreStatus.SUSPENDED -> WaselCrimson
                                            StoreStatus.PENDING -> Color(0xFF92400E)
                                        },
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "العمولة: ${effComm}%${if (isCustomComm) " (مخصصة)" else " (عامة)"} · ${if (deliveryType == DeliveryType.PLATFORM) "توصيل المنصة" else "توصيل المتجر"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    TextButton(onClick = { commissionDialogStore = store }) {
                                        Icon(Icons.Rounded.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تعديل العمولة")
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        Button(
                                            onClick = { onUpdateStore(store.id, StoreStatus.APPROVED, store.featured, deliveryType) },
                                            enabled = storeStatus != StoreStatus.APPROVED,
                                            colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                                        ) { Text("اعتماد") }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = { onUpdateStore(store.id, StoreStatus.SUSPENDED, store.featured, deliveryType) },
                                            enabled = storeStatus != StoreStatus.SUSPENDED,
                                        ) { Text("إيقاف") }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = { onUpdateStore(store.id, storeStatus, !store.featured, deliveryType) },
                                        ) { Text(if (store.featured) "إلغاء التمييز" else "تمييز") }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = {
                                                val next = if (deliveryType == DeliveryType.PLATFORM) DeliveryType.STORE else DeliveryType.PLATFORM
                                                onUpdateStore(store.id, storeStatus, store.featured, next)
                                            },
                                        ) { Text(if (deliveryType == DeliveryType.PLATFORM) "توصيل متجر" else "توصيل منصة") }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> { // Platform Commissions & Financial Ledger
                    item {
                        PlatformCommissionCard(
                            currentPercent = config.commissionPercent,
                            defaultDeliveryFee = config.defaultDeliveryFee,
                            defaultDriverPayout = config.defaultDriverPayout,
                            onApply = { pct, fee, payout ->
                                onSaveConfig(
                                    config.copy(
                                        commissionPercent = pct,
                                        defaultDeliveryFee = fee,
                                        defaultDriverPayout = payout,
                                    )
                                )
                            },
                        )
                    }
                    item {
                        KpiRow(
                            labelA = "صافي المتاجر",
                            valA = AccountingEngine.formatMoney(totalVendorNet, s.isRtl),
                            labelB = "مستحقات المندوبين",
                            valB = AccountingEngine.formatMoney(totalDriverUnsettled, s.isRtl),
                        )
                    }
                    item {
                        Text(
                            "دفتر القيود المالية (${ledger.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (ledger.isEmpty()) {
                        item {
                            Text(
                                "تظهر القيود المالية تلقائياً فور توصيل الطلبات وتحصيل قيمتها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(ledger, key = { it.id }) { entry ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.type} · #${entry.orderId.take(8)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "الإجمالي: ${AccountingEngine.formatMoney(entry.amount, s.isRtl)} · عمولة: ${AccountingEngine.formatMoney(entry.commissionAmount, s.isRtl)}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (entry.status != "SETTLED") {
                                    OutlinedButton(onClick = { onSettleLedger(entry.id) }) { Text("تسوية") }
                                } else {
                                    StatusPill("تمت التسوية", WaselEmerald.copy(alpha = 0.14f), WaselEmerald)
                                }
                            }
                        }
                    }
                }

                3 -> { // Users Management
                    item {
                        UsersManagementSection(
                            users = users,
                            onUpdateUserRole = onUpdateUserRole,
                            onToggleUserSuspended = onToggleUserSuspended,
                        )
                    }
                }

                4 -> { // Drivers Management
                    item {
                        Text(
                            "إدارة السائقين والمندوبين (${drivers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(drivers, key = { it.id.ifBlank { it.userId } }) { drv ->
                        val isApproved = drv.approvalStatus == ApprovalStatus.APPROVED.name
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${drv.name} · ${drv.vehicleType}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${drv.phone} · ${drv.vehiclePlate.ifBlank { "بدون لوحة" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    StatusPill(
                                        text = "${drv.approvalStatus} / ${drv.availabilityStatus}",
                                        containerColor = if (isApproved) WaselEmerald.copy(alpha = 0.14f) else WaselAmber.copy(alpha = 0.2f),
                                        contentColor = if (isApproved) WaselEmerald else Color(0xFF92400E),
                                    )
                                }
                                Text(
                                    "توصيلات مكتملة: ${drv.completedDeliveries} · أرباح: ${AccountingEngine.formatMoney(drv.totalEarnings, s.isRtl)} · غير مسوى: ${AccountingEngine.formatMoney(drv.unsettledBalance, s.isRtl)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (drv.lastLat != 0.0) {
                                    Text(
                                        "آخر موقع GPS: ${String.format(java.util.Locale.US, "%.4f, %.4f", drv.lastLat, drv.lastLng)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onUpdateDriver(drv.userId, ApprovalStatus.APPROVED) },
                                        enabled = !isApproved,
                                        colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                                    ) { Text("قبول / تفعيل") }
                                    OutlinedButton(onClick = { onUpdateDriver(drv.userId, ApprovalStatus.SUSPENDED) }) { Text("إيقاف") }
                                    if (drv.unsettledBalance > 0) {
                                        OutlinedButton(onClick = { onSettleDriver(drv) }) { Text("تسوية") }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> { // Orders + Smart Dispatch + Live Map Tracking
                    items(orders, key = { it.id }) { order ->
                        val candidates = DispatchEngine.rankDriversForOrder(driverPresence, order.storeLat, order.storeLng, order.zoneId)
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${order.id.take(8)} · ${order.storeName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OrderStatusPill(order.parsedStatus())
                                }
                                Text(
                                    "العميل: ${order.customerName} · المندوب: ${order.driverName.ifBlank { order.driverId.ifBlank { "غير معيّن" } }} · ${AccountingEngine.formatMoney(order.total, s.isRtl)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onTrackOrderOnMap(order) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تتبع الخريطة")
                                    }
                                    if (candidates.isNotEmpty() && order.driverId.isBlank()) {
                                        val best = candidates.first()
                                        Button(
                                            onClick = { onAssignDriver(order.id, best.driver.userId) },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                        ) {
                                            Text("تعيين الأقرب (${best.distanceKm} km)", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                6 -> { // Firebase Cloud Messaging (FCM) Console
                    item {
                        FcmAdminPanel(
                            fcmToken = fcmToken,
                            hasPermission = hasNotifPerm,
                            notifyVendor = notifyVendor,
                            notifyDriver = notifyDriver,
                            notifyCustomer = notifyCustomer,
                            onRequestPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onToggleTopic = onToggleTopicNotification,
                            onSendNotification = onSendPushNotification,
                        )
                    }
                }

                7 -> { // Brand Settings, Coupons, Zones & Support
                    item {
                        BrandConfigEditor(config = config, onSave = onSaveConfig)
                    }
                    item {
                        CouponZoneCreator(
                            couponCount = coupons.size,
                            zoneCount = zones.size,
                            onSaveCoupon = onSaveCoupon,
                            onSaveZone = onSaveZone,
                        )
                    }
                    if (tickets.isNotEmpty()) {
                        item {
                            Text("تذاكر الدعم والشكاوى (${tickets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(tickets, key = { it.id }) { ticket ->
                            var reply by remember { mutableStateOf(ticket.adminReply) }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${ticket.subject} · ${ticket.userName}", style = MaterialTheme.typography.titleSmall)
                                    Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("رد الإدارة") }, modifier = Modifier.fillMaxWidth())
                                    Button(onClick = { onReplyTicket(ticket.id, TicketStatus.RESOLVED, reply) }) { Text("إرسال وحل الشكوى") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    commissionDialogStore?.let { store ->
        var text by remember(store.id) {
            mutableStateOf(store.effectiveCommission(config.commissionPercent).toString())
        }
        AlertDialog(
            onDismissRequest = { commissionDialogStore = null },
            title = { Text("عمولة المتجر: ${store.nameAr}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "اترك القيمة -1 للعودة إلى عمولة المنصة الافتراضية (${config.commissionPercent}%).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نسبة العمولة %") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = text.toDoubleOrNull() ?: config.commissionPercent
                    onUpdateStoreCommission(store.id, value.coerceIn(-1.0, 50.0))
                    commissionDialogStore = null
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { commissionDialogStore = null }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun StoreRevenueChartCard(stores: List<Store>, orders: List<MarketplaceOrder>) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = WaselEmerald
    val data = stores.map { st ->
        val total = orders.filter { it.storeId == st.id }.sumOf { it.subtotal }
        st.nameAr to total
    }
    val maxVal = (data.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("مبيعات المتاجر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                if (data.isEmpty()) return@Canvas
                val barWidth = (size.width / (data.size * 1.8f)).coerceAtLeast(24f)
                val gap = (size.width - barWidth * data.size) / (data.size + 1)
                data.forEachIndexed { idx, (_, value) ->
                    val frac = (value / maxVal).toFloat().coerceIn(0.06f, 1f)
                    val h = size.height * frac
                    val x = gap + idx * (barWidth + gap)
                    drawRoundRect(
                        color = if (idx % 2 == 0) primary else secondary,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                data.forEach { (name, _) ->
                    Text(
                        text = name.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformCommissionCard(
    currentPercent: Double,
    defaultDeliveryFee: Double,
    defaultDriverPayout: Double,
    onApply: (percent: Double, deliveryFee: Double, driverPayout: Double) -> Unit,
) {
    var pctSlider by remember(currentPercent) { mutableFloatStateOf(currentPercent.toFloat()) }
    var feeText by remember(defaultDeliveryFee) { mutableStateOf(defaultDeliveryFee.toString()) }
    var payoutText by remember(defaultDriverPayout) { mutableStateOf(defaultDriverPayout.toString()) }

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("عمولة المنصة الافتراضية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill("${pctSlider.toInt()}%", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
            }
            Slider(
                value = pctSlider,
                onValueChange = { pctSlider = it },
                valueRange = 0f..35f,
                steps = 34,
                modifier = Modifier.testTag("admin_commission_slider"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = feeText, onValueChange = { feeText = it }, label = { Text("رسوم التوصيل") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = payoutText, onValueChange = { payoutText = it }, label = { Text("أجرة المندوب") }, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onApply(
                        pctSlider.toInt().toDouble(),
                        feeText.toDoubleOrNull() ?: defaultDeliveryFee,
                        payoutText.toDoubleOrNull() ?: defaultDriverPayout,
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_commission_button"),
            ) {
                Text("حفظ العمولات والتسعير")
            }
        }
    }
}

@Composable
private fun UsersManagementSection(
    users: List<UserProfile>,
    onUpdateUserRole: (String, String) -> Unit,
    onToggleUserSuspended: (String, Boolean) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    val filtered = users.filter { u ->
        val matchesRole = roleFilter == "ALL" || u.role.equals(roleFilter, ignoreCase = true)
        val matchesQuery = query.isBlank() || u.name.contains(query, true) || u.email.contains(query, true) || u.phone.contains(query, true)
        matchesRole && matchesQuery
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("ابحث بالاسم، الهاتف، أو البريد...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val roles = listOf("ALL" to "الكل", "CUSTOMER" to "العملاء", "VENDOR" to "البائعين", "DRIVER" to "السائقين", "ADMIN" to "الإدارة")
            items(roles) { (key, label) ->
                FilterChip(selected = roleFilter == key, onClick = { roleFilter = key }, label = { Text(label) })
            }
        }
        filtered.forEach { user ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            }
                            Column {
                                Text(user.name.ifBlank { user.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${user.phone} · ${user.email}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        StatusPill(
                            text = if (user.suspended) "موقوف" else user.role,
                            containerColor = if (user.suspended) WaselCrimson.copy(alpha = 0.14f) else WaselEmerald.copy(alpha = 0.14f),
                            contentColor = if (user.suspended) WaselCrimson else WaselEmerald,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val roleOptions = listOf("CUSTOMER" to "عميل", "VENDOR" to "بائع", "DRIVER" to "مندوب", "ADMIN" to "مدير")
                        items(roleOptions) { (rKey, rLabel) ->
                            FilterChip(
                                selected = user.role.equals(rKey, ignoreCase = true),
                                onClick = { onUpdateUserRole(user.userId.ifBlank { user.id }, rKey) },
                                label = { Text(rLabel) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onToggleUserSuspended(user.userId.ifBlank { user.id }, !user.suspended) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(if (user.suspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (user.suspended) "إعادة تفعيل الحساب" else "إيقاف الحساب مؤقتاً")
                    }
                }
            }
        }
    }
}

@Composable
private fun FcmAdminPanel(
    fcmToken: String,
    hasPermission: Boolean,
    notifyVendor: Boolean,
    notifyDriver: Boolean,
    notifyCustomer: Boolean,
    onRequestPermission: () -> Unit,
    onToggleTopic: (String, Boolean) -> Unit,
    onSendNotification: (role: String, title: String, body: String) -> Unit,
) {
    var targetRole by remember { mutableStateOf("VENDOR") }
    var title by remember { mutableStateOf("طلب جديد جاهز للتنفيذ") }
    var body by remember { mutableStateOf("يرجى مراجعة الطلبات الجديدة في تطبيق واصل فوراً.") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("حالة Firebase Cloud Messaging", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    StatusPill(
                        text = if (hasPermission) "مفعّل" else "بحاجة لإذن",
                        containerColor = if (hasPermission) WaselEmerald.copy(alpha = 0.14f) else WaselAmber.copy(alpha = 0.2f),
                        contentColor = if (hasPermission) WaselEmerald else Color(0xFF92400E),
                    )
                }
                Text(
                    text = if (fcmToken.isNotBlank()) "رمز الجهاز (FCM Token): ${fcmToken.take(28)}..." else "رمز الجهاز سيُزامن تلقائياً عند توفر Google Play Services.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("تفعيل إذن الإشعارات الفورية")
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("قنوات الاشتراك التلقائي (Topics)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TopicToggleRow("تنبيهات البائعين (wasel_vendors)", notifyVendor) { onToggleTopic("VENDOR", it) }
                TopicToggleRow("تنبيهات السائقين (wasel_drivers)", notifyDriver) { onToggleTopic("DRIVER", it) }
                TopicToggleRow("تنبيهات العملاء (wasel_customers)", notifyCustomer) { onToggleTopic("CUSTOMER", it) }
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("إرسال إشعار فوري تجريبي / بث مباشر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val targets = listOf("VENDOR" to "البائعين", "DRIVER" to "السائقين", "CUSTOMER" to "العملاء")
                    items(targets) { (k, lbl) ->
                        FilterChip(selected = targetRole == k, onClick = { targetRole = k }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الإشعار") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("نص الإشعار") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            onSendNotification(targetRole, title, body)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_send_fcm_button"),
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال الإشعار الآن")
                }
            }
        }
    }
}

@Composable
private fun TopicToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun KpiRow(labelA: String, valA: String, labelB: String, valB: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(labelA, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(valA, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(labelB, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(valB, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = WaselEmerald)
            }
        }
    }
}

@Composable
private fun BrandConfigEditor(config: AppConfig, onSave: (AppConfig) -> Unit) {
    var brandName by remember(config.brandName) { mutableStateOf(config.brandName) }
    var primaryHex by remember(config.primaryHex) { mutableStateOf(config.primaryHex) }
    var secondaryHex by remember(config.secondaryHex) { mutableStateOf(config.secondaryHex) }
    var commission by remember(config.commissionPercent) { mutableStateOf(config.commissionPercent.toString()) }
    var deliveryFee by remember(config.defaultDeliveryFee) { mutableStateOf(config.defaultDeliveryFee.toString()) }
    var workerUrl by remember(config.workerBaseUrl) { mutableStateOf(config.workerBaseUrl) }

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("الهوية التجارية وإعدادات المنصة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("اسم البراند") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("اللون الأساسي") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = secondaryHex, onValueChange = { secondaryHex = it }, label = { Text("اللون الثانوي") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = commission, onValueChange = { commission = it }, label = { Text("العمولة %") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = deliveryFee, onValueChange = { deliveryFee = it }, label = { Text("رسوم التوصيل") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = workerUrl, onValueChange = { workerUrl = it }, label = { Text("رابط Cloudflare Worker") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            brandName = brandName,
                            primaryHex = primaryHex,
                            secondaryHex = secondaryHex,
                            commissionPercent = commission.toDoubleOrNull() ?: 10.0,
                            defaultDeliveryFee = deliveryFee.toDoubleOrNull() ?: 20.0,
                            workerBaseUrl = workerUrl,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("حفظ وتطبيق الهوية فوراً") }
        }
    }
}

@Composable
private fun CouponZoneCreator(
    couponCount: Int,
    zoneCount: Int,
    onSaveCoupon: (String, Double, Double, Double, Boolean) -> Unit,
    onSaveZone: (String, String, Double, Double, Long) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var pct by remember { mutableStateOf("10") }
    var zoneName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("القاهرة") }
    var fee by remember { mutableStateOf("20") }
    var payout by remember { mutableStateOf("15") }

    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("الكوبونات ($couponCount)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("كود") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = pct, onValueChange = { pct = it }, label = { Text("نسبة %") }, modifier = Modifier.weight(1f))
            }
            Button(onClick = {
                if (code.isNotBlank()) {
                    onSaveCoupon(code, pct.toDoubleOrNull() ?: 10.0, 50.0, 50.0, true)
                    code = ""
                }
            }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("إضافة كوبون") }

            Text("مناطق التوصيل ($zoneCount)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = zoneName, onValueChange = { zoneName = it }, label = { Text("المنطقة") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text("رسوم العميل") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = payout, onValueChange = { payout = it }, label = { Text("أجرة المندوب") }, modifier = Modifier.weight(1f))
            }
            Button(onClick = {
                if (zoneName.isNotBlank()) {
                    onSaveZone(zoneName, city, fee.toDoubleOrNull() ?: 20.0, payout.toDoubleOrNull() ?: 15.0, 35L)
                    zoneName = ""
                }
            }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("إضافة منطقة") }
        }
    }
}
