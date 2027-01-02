package com.aistudio.wasel.driver

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.Wasel3DIconBadge
import com.aistudio.wasel.core.ui.components.Wasel3DStatTile
import com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush
import com.aistudio.wasel.core.ui.components.wasel3DCard
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

@Composable
fun DriverHomeDashboard(
    state: DriverUiState,
    onRefresh: () -> Unit,
    onToggleAvailability: (Boolean) -> Unit,
    onClaimOrder: (String) -> Unit,
    onOpenActiveOrders: () -> Unit,
    onOpenEarnings: () -> Unit,
    onOpenAccount: () -> Unit,
    onDismissError: () -> Unit,
) {
    val profile = state.profile
    val approved = profile?.approvalStatus == "APPROVED"
    val isOnline = profile?.availabilityStatus == "AVAILABLE"
    var hideEarnings by remember { mutableStateOf(false) }
    var sortByPayout by remember { mutableStateOf(false) }
    var dismissedIds by remember { mutableStateOf(setOf<String>()) }

    val activeOrder = remember(state.assignedOrders) {
        state.assignedOrders.firstOrNull { it.status !in setOf("DELIVERED", "CANCELLED") }
    }
    val visibleAvailable = remember(state.availableOrders, dismissedIds, sortByPayout, profile) {
        val base = state.availableOrders.filter { it.id !in dismissedIds }
        if (sortByPayout) {
            base.sortedByDescending { it.driverPayout }
        } else {
            val dLat = profile?.lastLat ?: 0.0
            val dLng = profile?.lastLng ?: 0.0
            base.sortedBy {
                if (GeoUtils.hasValidCoord(dLat, dLng) && GeoUtils.hasValidCoord(it.storeLat, it.storeLng)) {
                    GeoUtils.distanceKm(dLat, dLng, it.storeLat, it.storeLng)
                } else {
                    GeoUtils.distanceKm(it.storeLat, it.storeLng, it.customerLat, it.customerLng)
                }
            }
        }
    }
    val mapOrder = activeOrder ?: visibleAvailable.firstOrNull()
    val avgPayout = remember(state.earnings.entries) {
        if (state.earnings.entries.isEmpty()) 0.0 else state.earnings.entries.map { it.driverPayout }.average()
    }
    val todayStats = remember(state.earnings.entries, state.assignedOrders) {
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val yesterdayStart = todayStart - 86_400_000L
        val todayEarn = state.earnings.entries.filter { it.createdAt >= todayStart }.sumOf { it.driverPayout }
        val yestEarn = state.earnings.entries.filter { it.createdAt in yesterdayStart until todayStart }.sumOf { it.driverPayout }
        val pctVsYest = if (yestEarn > 0.0) (((todayEarn - yestEarn) / yestEarn) * 100.0).toInt() else null
        val totalKm = state.assignedOrders
            .filter { it.status == "DELIVERED" || it.status in setOf("PICKED_UP", "ON_THE_WAY") }
            .sumOf { GeoUtils.distanceKm(it.storeLat, it.storeLng, it.customerLat, it.customerLng) }
        val activeSpanHours = run {
            val todayTimestamps = state.earnings.entries.filter { it.createdAt >= todayStart }.map { it.createdAt }
            if (todayTimestamps.size >= 2) {
                ((todayTimestamps.max() - todayTimestamps.min()) / 3_600_000.0).coerceAtLeast(1.0)
            } else if (todayTimestamps.isNotEmpty() || state.profile?.availabilityStatus == "AVAILABLE") {
                1.0
            } else 0.0
        }
        val earnPerHour = if (activeSpanHours > 0.0) todayEarn / activeSpanHours else 0.0
        listOf(todayEarn, pctVsYest, totalKm, activeSpanHours, earnPerHour)
    }
    val todayEarnings = todayStats[0] as Double
    val pctVsYesterday = todayStats[1] as Int?
    val totalDistanceKm = todayStats[2] as Double
    val workHours = todayStats[3] as Double
    val avgPerHour = todayStats[4] as Double
    var detailOrder by remember { mutableStateOf<OrderDto?>(null) }

    detailOrder?.let { d ->
        val pickupDist = if (GeoUtils.hasValidCoord(profile?.lastLat ?: 0.0, profile?.lastLng ?: 0.0)) {
            GeoUtils.distanceKm(profile!!.lastLat, profile.lastLng, d.storeLat, d.storeLng)
        } else 0.0
        val tripDist = GeoUtils.distanceKm(d.storeLat, d.storeLng, d.customerLat, d.customerLng)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { detailOrder = null },
            title = { Text("تفاصيل الطلب #${d.id.takeLast(6)}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("المتجر: ${d.storeName}", fontWeight = FontWeight.Bold)
                    Text("العميل: ${d.customerName}")
                    Text("العنوان: ${d.deliveryAddress}")
                    if (pickupDist > 0.0) Text("المسافة للمتجر: ${String.format(Locale.US, "%.1f", pickupDist)} كم")
                    if (tripDist > 0.0) Text("مسافة التوصيل: ${String.format(Locale.US, "%.1f", tripDist)} كم")
                    Text("أجرة التوصيل: ${GeoUtils.formatCurrency(d.driverPayout)}", color = WaselBrandColors.BrandOrange, fontWeight = FontWeight.Bold)
                    Text("الدفع: ${if (d.paymentStatus == "PAID") "مدفوع مسبقاً" else "نقدي عند الاستلام • ${GeoUtils.formatCurrency(d.total)}"}")
                    if (d.notes.isNotBlank()) Text("ملاحظات: ${d.notes}", color = WaselBrandColors.Muted)
                }
            },
            confirmButton = {
                Button(onClick = { onClaimOrder(d.id); detailOrder = null }) { Text("قبول الطلب") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { detailOrder = null }) { Text("إغلاق") }
            },
        )
    }

    val driverName = profile?.name.orEmpty().ifBlank { state.user?.name.orEmpty().ifBlank { "كابتن التوصيل" } }
    val driverCode = profile?.vehiclePlate.orEmpty().ifBlank {
        profile?.userId.orEmpty().takeLast(4).ifBlank { state.user?.id.orEmpty().takeLast(4) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselBrandColors.Background),
        contentPadding = PaddingValues(bottom = 100.dp),
    ) {
        item {
            DriverTopHeader(
                name = driverName,
                code = driverCode,
                badgeCount = visibleAvailable.size,
                onAvatarClick = onOpenAccount,
                onBellClick = onOpenActiveOrders,
                onRefreshClick = onRefresh,
            )
        }

        if (!state.errorMessage.isNullOrBlank()) {
            item {
                ErrorBanner(
                    message = state.errorMessage,
                    onDismiss = onDismissError,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }

        item {
            DriverEarningsHeroCard(
                totalEarnings = state.earnings.summary.totalEarnings,
                completedCount = state.earnings.summary.completedDeliveries,
                unsettledBalance = state.earnings.summary.unsettledBalance,
                approved = approved,
                hideEarnings = hideEarnings,
                onToggleVisibility = { hideEarnings = !hideEarnings },
                onClickEarnings = onOpenEarnings,
            )
        }

        item {
            DriverStatusStrip(
                isOnline = isOnline,
                approved = approved,
                newOrdersCount = visibleAvailable.size,
                avgPayout = avgPayout,
                onToggleAvailability = onToggleAvailability,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DriverMiniKpiCard(
                    label = "أرباح اليوم",
                    value = GeoUtils.formatCurrency(if (todayEarnings > 0) todayEarnings else state.earnings.summary.totalEarnings),
                    sub = pctVsYesterday?.let { "${if (it >= 0) "+" else ""}$it% عن أمس" } ?: "مجموع الحساب",
                    modifier = Modifier.weight(1f),
                )
                DriverMiniKpiCard(
                    label = "المسافة الكلية",
                    value = "${String.format(Locale.US, "%.1f", totalDistanceKm)} كم",
                    sub = "${state.earnings.summary.completedDeliveries} توصيلة",
                    modifier = Modifier.weight(1f),
                )
                DriverMiniKpiCard(
                    label = "المعدل/ساعة",
                    value = GeoUtils.formatCurrency(avgPerHour),
                    sub = "${String.format(Locale.US, "%.1f", workHours)} س عمل",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            DriverEmbeddedRouteMap(
                order = mapOrder,
                driverLat = profile?.lastLat ?: 0.0,
                driverLng = profile?.lastLng ?: 0.0,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الطلبات المتاحة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(WaselBrandColors.BrandOrange)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${visibleAvailable.size}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text("قريبة منك", style = MaterialTheme.typography.labelMedium, color = WaselBrandColors.Muted)
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WaselBrandColors.Border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { sortByPayout = !sortByPayout }
                        .testTag("driver_sort_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (sortByPayout) "ترتيب: الأعلى أجراً" else "ترتيب: الأقرب",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(Icons.Rounded.SwapVert, contentDescription = "تبديل الترتيب", modifier = Modifier.size(16.dp), tint = WaselBrandColors.Ink)
                    }
                }
            }
        }

        if (!approved) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "حسابك قيد المراجعة",
                        subtitle = "ستظهر الطلبات المتاحة للتوصيل فور اعتماد حسابك من الإدارة.",
                        icon = Icons.Rounded.DeliveryDining,
                    )
                }
            }
        } else if (visibleAvailable.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "لا توجد طلبات متاحة حالياً",
                        subtitle = if (dismissedIds.isNotEmpty()) "أخفيت بعض الطلبات مؤقتاً — اضغط تحديث لإظهارها." else "عندما يجهز متجر طلباً سيظهر هنا فوراً للقبول.",
                        icon = Icons.Rounded.TwoWheeler,
                    )
                }
            }
        } else {
            itemsIndexed(visibleAvailable, key = { _, o -> o.id }) { index, order ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { detailOrder = order },
                ) {
                    if (index == 0) {
                        FeaturedAvailableOrderCard(
                            order = order,
                            driverLat = profile.lastLat,
                            driverLng = profile.lastLng,
                            onAccept = { onClaimOrder(order.id) },
                            onReject = { dismissedIds = dismissedIds + order.id },
                        )
                    } else {
                        SecondaryAvailableOrderCard(
                            order = order,
                            driverLat = profile.lastLat,
                            driverLng = profile.lastLng,
                            onAccept = { onClaimOrder(order.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverTopHeader(
    name: String,
    code: String,
    badgeCount: Int,
    onAvatarClick: () -> Unit,
    onBellClick: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    Surface(
        color = WaselBrandColors.Surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, WaselBrandColors.Border),
        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAvatarClick)
                    .padding(end = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(WaselBrandColors.BrandPeachStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = name.firstOrNull()?.toString() ?: "ك",
                        style = MaterialTheme.typography.titleLarge,
                        color = WaselBrandColors.BrandOrange,
                    )
                }
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(WaselBrandColors.BrandOrange))
                        Text(
                            if (code.isNotBlank()) "كابتن توصيل • $code" else "كابتن توصيل",
                            style = MaterialTheme.typography.labelMedium,
                            color = WaselBrandColors.Muted,
                            maxLines = 1,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WaselBrandColors.Background,
                        border = BorderStroke(1.dp, WaselBrandColors.Border),
                    ) {
                        IconButton(onClick = onBellClick, modifier = Modifier.testTag("driver_bell_button")) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "الطلبات والإشعارات", tint = WaselBrandColors.Ink)
                        }
                    }
                    if (badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(WaselBrandColors.BrandOrange)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text("$badgeCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WaselBrandColors.Background,
                    border = BorderStroke(1.dp, WaselBrandColors.Border),
                ) {
                    IconButton(onClick = onRefreshClick, modifier = Modifier.testTag("driver_refresh_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = "تحديث البيانات", tint = WaselBrandColors.Ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverEarningsHeroCard(
    totalEarnings: Double,
    completedCount: Int,
    unsettledBalance: Double,
    approved: Boolean,
    hideEarnings: Boolean,
    onToggleVisibility: () -> Unit,
    onClickEarnings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(WaselBrandColors.BrandOrangeDeep, WaselBrandColors.BrandOrange, WaselBrandColors.BrandOrangeBright),
                ),
            )
            .clickable(onClick = onClickEarnings),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Subtle white swoosh at top-end and line-art scooter silhouette
            val swoosh = Path().apply {
                moveTo(size.width * 0.70f, 0f)
                quadraticTo(size.width * 0.62f, size.height * 0.62f, size.width * 0.90f, size.height * 0.95f)
                lineTo(size.width, size.height * 0.40f)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(swoosh, color = Color.White.copy(alpha = 0.14f))

            val sc = Color.White.copy(alpha = 0.22f)
            val stroke = Stroke(width = 4f, cap = StrokeCap.Round)
            val baseY = size.height * 0.78f
            val baseX = size.width * 0.42f
            drawCircle(sc, radius = 16f, center = Offset(baseX, baseY), style = stroke)
            drawCircle(sc, radius = 16f, center = Offset(baseX + 66f, baseY), style = stroke)
            drawRoundRect(sc, topLeft = Offset(baseX - 8f, baseY - 38f), size = Size(48f, 24f), cornerRadius = CornerRadius(8f, 8f), style = stroke)
            drawLine(sc, start = Offset(baseX + 54f, baseY - 46f), end = Offset(baseX + 64f, baseY - 6f), strokeWidth = 4f)
            drawLine(sc, start = Offset(baseX + 44f, baseY - 48f), end = Offset(baseX + 62f, baseY - 48f), strokeWidth = 4f)
            drawCircle(sc, radius = 11f, center = Offset(baseX + 18f, baseY - 62f), style = stroke)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("أرباح اليوم", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.92f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (hideEarnings) "••••••" else GeoUtils.formatCurrency(totalEarnings),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                    IconButton(onClick = onToggleVisibility, modifier = Modifier.testTag("driver_toggle_earnings_eye")) {
                        Icon(
                            imageVector = if (hideEarnings) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (hideEarnings) "إظهار الأرباح" else "إخفاء الأرباح",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "$completedCount توصيلة مكتملة",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HeroMiniStat("$completedCount", "طلب مكتمل")
                    HorizontalDivider(color = Color.White.copy(alpha = 0.24f))
                    HeroMiniStat(GeoUtils.formatCurrency(unsettledBalance), "غير مسوّى")
                    HorizontalDivider(color = Color.White.copy(alpha = 0.24f))
                    HeroMiniStat(if (approved) "معتمد" else "مراجعة", "الحساب")
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun DriverStatusStrip(
    isOnline: Boolean,
    approved: Boolean,
    newOrdersCount: Int,
    avgPayout: Double,
    onToggleAvailability: (Boolean) -> Unit,
) {
    Surface(
        color = WaselBrandColors.Surface,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, WaselBrandColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1.25f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Switch(
                    checked = isOnline,
                    enabled = approved,
                    onCheckedChange = onToggleAvailability,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = WaselBrandColors.BrandOrange,
                        checkedThumbColor = Color.White,
                    ),
                    modifier = Modifier.testTag("driver_availability_switch"),
                )
                Column {
                    Text(if (isOnline) "متاح الآن" else "غير متصل", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) WaselBrandColors.Success else WaselBrandColors.Muted),
                    )
                }
            }

            VerticalDivider(modifier = Modifier.height(34.dp), color = WaselBrandColors.Border)

            Row(
                modifier = Modifier.weight(0.95f).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp), tint = WaselBrandColors.Ink)
                Spacer(modifier = Modifier.width(5.dp))
                Column {
                    Text("$newOrdersCount", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    Text("طلبات جديدة", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1)
                }
            }

            VerticalDivider(modifier = Modifier.height(34.dp), color = WaselBrandColors.Border)

            Row(
                modifier = Modifier.weight(1.05f).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp), tint = WaselBrandColors.Ink)
                Spacer(modifier = Modifier.width(5.dp))
                Column {
                    Text(GeoUtils.formatCurrency(avgPayout), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("متوسط التوصيلة", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DriverMiniKpiCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Wasel3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = WaselBrandColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.BrandOrange, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DriverEmbeddedRouteMap(
    order: OrderDto?,
    driverLat: Double,
    driverLng: Double,
) {
    val context = LocalContext.current
    var zoom by remember { mutableIntStateOf(14) }
    var mapLayer by remember { mutableIntStateOf(0) } // 0 قياسي, 1 تضاريس, 2 خفيف
    val storeLat = order?.storeLat ?: 0.0
    val storeLng = order?.storeLng ?: 0.0
    val custLat = order?.customerLat ?: 0.0
    val custLng = order?.customerLng ?: 0.0
    val effDrvLat = if (GeoUtils.hasValidCoord(order?.driverLat ?: 0.0, order?.driverLng ?: 0.0)) order!!.driverLat else driverLat
    val effDrvLng = if (GeoUtils.hasValidCoord(order?.driverLat ?: 0.0, order?.driverLng ?: 0.0)) order!!.driverLng else driverLng

    val hasDriver = GeoUtils.hasValidCoord(effDrvLat, effDrvLng)
    val hasStore = GeoUtils.hasValidCoord(storeLat, storeLng)
    val hasCustomer = GeoUtils.hasValidCoord(custLat, custLng)

    val centerLat = when {
        hasStore && hasCustomer -> (storeLat + custLat) / 2.0
        hasDriver -> effDrvLat
        hasStore -> storeLat
        else -> 30.0444
    }
    val centerLng = when {
        hasStore && hasCustomer -> (storeLng + custLng) / 2.0
        hasDriver -> effDrvLng
        hasStore -> storeLng
        else -> 31.2357
    }

    val n = (1 shl zoom).toDouble()
    val tileX = floor((centerLng + 180.0) / 360.0 * n).toInt().coerceIn(0, (1 shl zoom) - 1)
    val latRad = Math.toRadians(centerLat.coerceIn(-85.0, 85.0))
    val tileY = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, (1 shl zoom) - 1)
    val tileUrl = when (mapLayer) {
        1 -> "https://tile.opentopomap.org/$zoom/$tileX/$tileY.png"
        2 -> "https://basemaps.cartocdn.com/light_all/$zoom/$tileX/$tileY.png"
        else -> "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"
    }
    val layerLabel = when (mapLayer) {
        1 -> "تضاريس"
        2 -> "خفيف"
        else -> "قياسي"
    }

    val distKm = if (hasStore && hasCustomer) GeoUtils.distanceKm(storeLat, storeLng, custLat, custLng) else 0.0
    val pickupKm = if (hasDriver && hasStore) GeoUtils.distanceKm(effDrvLat, effDrvLng, storeLat, storeLng) else 0.0
    val etaMin = if (distKm > 0.0) GeoUtils.estimateEtaMinutes(distKm) else 0

    val pulse by rememberInfiniteTransition(label = "driverHomePulse").animateFloat(
        initialValue = 16f,
        targetValue = 34f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Restart),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(235.dp)
            .background(Color(0xFFE9ECEF)),
    ) {
        AsyncImage(
            model = tileUrl,
            contentDescription = "خريطة مسار التوصيل",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val pickup = Offset(size.width * 0.50f, size.height * 0.30f)
            val dropoff = Offset(size.width * 0.16f, size.height * 0.72f)
            val rider = Offset(size.width * 0.36f, size.height * 0.54f)

            val route = Path().apply {
                moveTo(pickup.x, pickup.y)
                lineTo(size.width * 0.44f, size.height * 0.44f)
                lineTo(size.width * 0.48f, size.height * 0.58f)
                lineTo(size.width * 0.36f, size.height * 0.54f)
                lineTo(dropoff.x, dropoff.y)
            }
            drawPath(
                route,
                color = WaselBrandColors.BrandOrange,
                style = Stroke(width = 7f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))),
            )

            // Pickup marker
            drawCircle(Color.White, radius = 19f, center = pickup)
            drawCircle(WaselBrandColors.BrandOrange, radius = 14f, center = pickup)
            // Dropoff marker
            drawCircle(Color.White, radius = 19f, center = dropoff)
            drawCircle(WaselBrandColors.Danger, radius = 14f, center = dropoff)
            // Rider marker with pulse
            drawCircle(WaselBrandColors.BrandOrange.copy(alpha = 0.25f), radius = pulse, center = rider)
            drawCircle(WaselBrandColors.BrandOrange, radius = 14f, center = rider)
            drawCircle(Color.White, radius = 5.5f, center = rider)
        }

        // Pickup tooltip pill
        Surface(
            color = Color.White.copy(alpha = 0.96f),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 14.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text("نقطة الاستلام", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = if (order != null) {
                        val dText = if (pickupKm > 0) " • ${String.format(Locale.US, "%.1f", pickupKm)} كم" else ""
                        "${order.storeName}$dText"
                    } else "بانتظار طلب متاح",
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Delivery tooltip pill
        Surface(
            color = Color.White.copy(alpha = 0.96f),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 18.dp, start = 14.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text("نقطة التسليم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = if (order != null) {
                        val dText = if (distKm > 0) " • ${String.format(Locale.US, "%.1f", distKm)} كم" else ""
                        "${order.deliveryAddress.take(22)}$dText"
                    } else "موقع العميل",
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                )
            }
        }

        // Zoom & recenter buttons
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(shape = CircleShape, color = WaselBrandColors.SurfaceHighlight, shadowElevation = 5.dp, border = BorderStroke(1.dp, WaselBrandColors.Border)) {
                IconButton(onClick = { zoom = 14 }, modifier = Modifier.testTag("driver_map_recenter")) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "توسيط الموقع", tint = WaselBrandColors.BrandOrange, modifier = Modifier.size(20.dp))
                }
            }
            Surface(shape = CircleShape, color = WaselBrandColors.SurfaceHighlight, shadowElevation = 5.dp, border = BorderStroke(1.dp, WaselBrandColors.Border)) {
                IconButton(onClick = { zoom = (zoom + 1).coerceAtMost(18) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "تكبير", tint = WaselBrandColors.Ink, modifier = Modifier.size(20.dp))
                }
            }
            Surface(shape = CircleShape, color = WaselBrandColors.SurfaceHighlight, shadowElevation = 5.dp, border = BorderStroke(1.dp, WaselBrandColors.Border)) {
                IconButton(onClick = { zoom = (zoom - 1).coerceAtLeast(10) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "تصغير", tint = WaselBrandColors.Ink, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                onClick = { mapLayer = (mapLayer + 1) % 3 },
                shape = RoundedCornerShape(999.dp),
                color = WaselBrandColors.SurfaceHighlight,
                shadowElevation = 5.dp,
                border = BorderStroke(1.dp, WaselBrandColors.Border),
                modifier = Modifier.testTag("driver_map_layer_switch"),
            ) {
                Text(
                    text = layerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = WaselBrandColors.BrandOrange,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                )
            }
        }

        // Floating ETA & route pill
        Surface(
            color = WaselBrandColors.SurfaceHighlight,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, WaselBrandColors.Border),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = order != null) {
                    order?.let {
                        val goStore = it.status in setOf("WAITING_FOR_DRIVER", "DRIVER_ASSIGNED", "READY")
                        GeoUtils.openExternalNavigation(
                            context,
                            if (goStore) it.storeLat else it.customerLat,
                            if (goStore) it.storeLng else it.customerLng,
                            if (goStore) it.storeName else it.deliveryAddress,
                        )
                    }
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column {
                    Text("المسار", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (etaMin > 0) "$etaMin دقيقة" else "ملاحة",
                        style = MaterialTheme.typography.labelSmall,
                        color = WaselBrandColors.Muted,
                    )
                }
                Icon(Icons.Rounded.Navigation, contentDescription = "فتح الملاحة", tint = WaselBrandColors.BrandOrange, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun FeaturedAvailableOrderCard(
    order: OrderDto,
    driverLat: Double,
    driverLng: Double,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    val pickupKm = if (GeoUtils.hasValidCoord(driverLat, driverLng) && GeoUtils.hasValidCoord(order.storeLat, order.storeLng)) {
        GeoUtils.distanceKm(driverLat, driverLng, order.storeLat, order.storeLng)
    } else 0.0
    val tripKm = GeoUtils.distanceKm(order.storeLat, order.storeLng, order.customerLat, order.customerLng)

    Wasel3DCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 7.dp,
        topColor = Color(0xFFFFF8EC),
        bottomColor = Color(0xFFEDD8B8),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = WaselBrandColors.BrandOrange, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            "طلب جديد",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text("#${order.id.takeLast(6)}", style = MaterialTheme.typography.labelMedium, color = WaselBrandColors.Muted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        GeoUtils.formatCurrency(order.driverPayout),
                        style = MaterialTheme.typography.titleLarge,
                        color = WaselBrandColors.BrandOrange,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text("أجرة التوصيل", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted)
                }
            }

            // Store pickup row
            OrderEndpointRow(
                icon = Icons.Rounded.Storefront,
                iconBg = WaselBrandColors.BrandPeach,
                iconTint = WaselBrandColors.BrandOrange,
                title = order.storeName.ifBlank { "متجر شريك" },
                subtitle = "نقطة الاستلام • تجهيز ~${order.prepMinutes} دقيقة",
                distanceKm = pickupKm,
                showBike = true,
            )

            // Delivery dropoff row
            OrderEndpointRow(
                icon = Icons.Rounded.LocationOn,
                iconBg = WaselBrandColors.TealContainer,
                iconTint = WaselBrandColors.Teal,
                title = order.deliveryAddress.ifBlank { "عنوان العميل" },
                subtitle = order.customerName.ifBlank { "العميل" },
                distanceKm = tripKm,
                showBike = false,
            )

            HorizontalDivider(color = WaselBrandColors.Border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp), tint = WaselBrandColors.Muted)
                    Text(
                        if (order.paymentStatus == "PAID") "مدفوع مسبقاً" else "الدفع عند الاستلام • ${GeoUtils.formatCurrency(order.total)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WaselBrandColors.Ink,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp), tint = WaselBrandColors.Muted)
                    Text("${order.prepMinutes} د", style = MaterialTheme.typography.labelMedium, color = WaselBrandColors.Muted)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = WaselBrandColors.BrandOrange),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("claim_order_${order.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(WaselBrandColors.SurfaceHighlight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = WaselBrandColors.BrandOrange,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("قبول الطلب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, WaselBrandColors.Border),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onReject)
                        .testTag("reject_order_${order.id}"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "رفض الطلب", tint = WaselBrandColors.Danger, modifier = Modifier.size(18.dp))
                        Text("رفض", fontSize = 9.sp, color = WaselBrandColors.Danger, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryAvailableOrderCard(
    order: OrderDto,
    driverLat: Double,
    driverLng: Double,
    onAccept: () -> Unit,
) {
    val pickupKm = if (GeoUtils.hasValidCoord(driverLat, driverLng) && GeoUtils.hasValidCoord(order.storeLat, order.storeLng)) {
        GeoUtils.distanceKm(driverLat, driverLng, order.storeLat, order.storeLng)
    } else 0.0
    val tripKm = GeoUtils.distanceKm(order.storeLat, order.storeLng, order.customerLat, order.customerLng)

    Wasel3DCard(
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    color = WaselBrandColors.BrandPeach,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.55f)),
                ) {
                    Text(
                        "طلب جديد",
                        color = WaselBrandColors.BrandOrange,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        GeoUtils.formatCurrency(order.driverPayout),
                        style = MaterialTheme.typography.titleMedium,
                        color = WaselBrandColors.BrandOrange,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text("أجرة التوصيل", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted)
                }
            }

            OrderEndpointRow(
                icon = Icons.Rounded.Storefront,
                iconBg = WaselBrandColors.BrandPeach,
                iconTint = WaselBrandColors.BrandOrange,
                title = order.storeName.ifBlank { "متجر شريك" },
                subtitle = "#${order.id.takeLast(6)}",
                distanceKm = pickupKm,
                showBike = false,
            )

            OrderEndpointRow(
                icon = Icons.Rounded.LocationOn,
                iconBg = WaselBrandColors.TealContainer,
                iconTint = WaselBrandColors.Teal,
                title = order.deliveryAddress.ifBlank { "عنوان العميل" },
                subtitle = if (order.paymentStatus == "PAID") "مدفوع" else "تحصيل ${GeoUtils.formatCurrency(order.total)}",
                distanceKm = tripKm,
                showBike = false,
            )

            OutlinedButton(
                onClick = onAccept,
                border = BorderStroke(1.dp, WaselBrandColors.BrandOrange),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_order_${order.id}"),
            ) {
                Text("التفاصيل والقبول", color = WaselBrandColors.BrandOrange, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OrderEndpointRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    distanceKm: Double,
    showBike: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (distanceKm > 0.0) {
            Surface(color = WaselBrandColors.BrandPeach, shape = RoundedCornerShape(999.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (showBike) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, modifier = Modifier.size(13.dp), tint = WaselBrandColors.BrandOrange)
                    }
                    Text(
                        "${String.format(Locale.US, "%.1f", distanceKm)} كم",
                        style = MaterialTheme.typography.labelSmall,
                        color = WaselBrandColors.BrandOrange,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun DriverAccountTab(
    state: DriverUiState,
    onLogout: () -> Unit,
) {
    val profile = state.profile
    val name = profile?.name.orEmpty().ifBlank { state.user?.name.orEmpty().ifBlank { "كابتن التوصيل" } }
    val isAvailable = profile?.availabilityStatus?.uppercase() == "AVAILABLE"
    val completed = state.earnings.summary.completedDeliveries
    val totalEarnings = state.earnings.summary.totalEarnings
    val unsettled = state.earnings.summary.unsettledBalance
    val activeCount = state.assignedOrders.count { it.status !in setOf("DELIVERED", "CANCELLED") }
    val estKm = state.assignedOrders.sumOf { ord ->
        if (GeoUtils.hasValidCoord(ord.storeLat, ord.storeLng) && GeoUtils.hasValidCoord(ord.customerLat, ord.customerLng)) {
            GeoUtils.distanceKm(ord.storeLat, ord.storeLng, ord.customerLat, ord.customerLng)
        } else {
            0.0
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 3D Driver Profile Hero Card
        item {
            Wasel3DCard(
                shape = RoundedCornerShape(22.dp),
                elevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .wasel3DCard(
                                    shape = CircleShape,
                                    elevation = 5.dp,
                                    topColor = Color(0xFFFF962E),
                                    bottomColor = WaselBrandColors.BrandOrangeDeep,
                                    borderTop = Color.White.copy(alpha = 0.7f),
                                    borderBottom = Color(0xFF9C3200),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = name.firstOrNull()?.toString() ?: "ك",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFFFFBF4),
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = WaselBrandColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                state.user?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = WaselBrandColors.Muted,
                            )
                            if (!profile?.phone.isNullOrBlank() || !state.user?.phone.isNullOrBlank()) {
                                Text(
                                    profile?.phone.orEmpty().ifBlank { state.user?.phone.orEmpty() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WaselBrandColors.BrandOrangeDeep,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(profile?.approvalStatus ?: "PENDING")
                        Surface(
                            color = if (isAvailable) WaselBrandColors.SuccessContainer else WaselBrandColors.WarningContainer,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isAvailable) WaselBrandColors.Success.copy(alpha = 0.45f) else WaselBrandColors.Warning.copy(alpha = 0.45f),
                            ),
                        ) {
                            Text(
                                text = if (isAvailable) "متاح للتوصيل" else "غير متاح الآن",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAvailable) WaselBrandColors.Success else WaselBrandColors.Warning,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            color = WaselBrandColors.BrandPeach,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "حساب مندوب",
                                style = MaterialTheme.typography.labelSmall,
                                color = WaselBrandColors.BrandOrangeDeep,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3D Driver KPIs Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "التوصيلات المكتملة",
                    value = "$completed",
                    icon = Icons.Rounded.DeliveryDining,
                    accentColor = WaselBrandColors.BrandOrange,
                    subtitle = "$activeCount مهمة حالية",
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "المسافة المسجلة",
                    value = "${String.format(Locale.US, "%.1f", estKm)} كم",
                    icon = Icons.AutoMirrored.Rounded.DirectionsBike,
                    accentColor = WaselBrandColors.Teal,
                    subtitle = "رحلات التوصيل",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "إجمالي الأرباح",
                    value = GeoUtils.formatCurrency(totalEarnings),
                    icon = Icons.Rounded.Payments,
                    accentColor = WaselBrandColors.Success,
                    subtitle = "صافي الكابتن",
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "الرصيد المتاح",
                    value = GeoUtils.formatCurrency(unsettled),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = WaselBrandColors.Warning,
                    subtitle = "قابل للسحب",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3D Vehicle & Payout Details Card
        item {
            Wasel3DCard(shape = RoundedCornerShape(20.dp), elevation = 5.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Wasel3DIconBadge(
                            icon = Icons.Rounded.TwoWheeler,
                            accentColor = WaselBrandColors.BrandOrange,
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                        Text(
                            "بيانات المركبة وحساب الصرف",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WaselBrandColors.Ink,
                        )
                    }
                    HorizontalDivider(color = WaselBrandColors.Border)
                    AccountInfoRow("الهاتف", profile?.phone.orEmpty().ifBlank { state.user?.phone.orEmpty() })
                    AccountInfoRow("نوع المركبة", profile?.vehicleType.orEmpty().ifBlank { "MOTORCYCLE" })
                    AccountInfoRow("رقم اللوحة", profile?.vehiclePlate.orEmpty().ifBlank { "غير مسجل" })
                    AccountInfoRow("حساب الصرف", profile?.payoutAccount.orEmpty().ifBlank { "غير محدد" })
                    AccountInfoRow("المنطقة", profile?.zoneId.orEmpty().ifBlank { "كل المناطق" })
                }
            }
        }

        item {
            FirebaseSyncCard(role = "DRIVER")
        }

        item {
            Wasel3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("driver_logout_button"),
                shape = RoundedCornerShape(16.dp),
                elevation = 4.dp,
                topColor = Color(0xFFFFF0EE),
                bottomColor = Color(0xFFF5D8D3),
                onClick = onLogout,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج", tint = WaselBrandColors.Danger)
                    Text("  تسجيل الخروج", color = WaselBrandColors.Danger, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AccountInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Muted)
        Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Ink, fontWeight = FontWeight.Bold)
    }
}
