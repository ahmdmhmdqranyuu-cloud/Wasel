package com.aistudio.wasel.customer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.model.OrderTrackingResponse
import com.aistudio.wasel.core.ui.components.OrderTimeline
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

private enum class MapFocusTarget {
    ROUTE,
    DRIVER,
    STORE,
    CUSTOMER,
}

private data class TrackingStep(val label: String, val index: Int)

private val TrackingSteps = listOf(
    TrackingStep("الطلب", 0),
    TrackingStep("قبول", 1),
    TrackingStep("تجهيز", 2),
    TrackingStep("استلام", 3),
    TrackingStep("بالطريق", 4),
    TrackingStep("وصل", 5),
)

private fun statusToStepIndex(status: String): Int = when (status.uppercase(Locale.US)) {
    "PENDING" -> 0
    "ACCEPTED" -> 1
    "PREPARING", "READY", "WAITING_FOR_DRIVER" -> 2
    "DRIVER_ASSIGNED", "PICKED_UP" -> 3
    "ON_THE_WAY" -> 4
    "DELIVERED" -> 5
    else -> -1
}

private fun latLngToWorldXY(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
    val scale = (1 shl zoom).toDouble() * 256.0
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val x = (lng + 180.0) / 360.0 * scale
    val rad = Math.toRadians(clampedLat)
    val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * scale
    return x to y
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerLiveTrackingScreen(
    tracking: OrderTrackingResponse,
    isFirestoreLive: Boolean,
    lastUpdatedMs: Long,
    onBack: () -> Unit,
    onRefresh: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitReview: (String, Int, String) -> Unit,
) {
    val context = LocalContext.current
    val order = tracking.order
    val orderItems = remember(order.itemsJson) { SalesAnalyticsEngine.parseOrderItems(order.itemsJson) }
    val activeStep = statusToStepIndex(order.status)
    val isFinished = order.status in setOf("DELIVERED", "CANCELLED")

    var focus by remember { mutableStateOf(MapFocusTarget.ROUTE) }
    var zoom by remember { mutableIntStateOf(14) }
    var receiptExpanded by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var secondsSinceUpdate by remember(lastUpdatedMs) { mutableIntStateOf(0) }

    BackHandler { onBack() }

    LaunchedEffect(order.id, order.status) {
        if (!isFinished) {
            while (true) {
                delay(6000)
                onRefresh(order.id)
            }
        }
    }

    LaunchedEffect(lastUpdatedMs) {
        while (true) {
            secondsSinceUpdate = if (lastUpdatedMs > 0L) {
                ((System.currentTimeMillis() - lastUpdatedMs) / 1000L).toInt().coerceAtLeast(0)
            } else 0
            delay(1000)
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("إلغاء الطلب #${order.id}؟") },
            text = { Text("يمكن إلغاء الطلب مجاناً قبل قبول المتجر فقط.") },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelOrder(order.id)
                        showCancelDialog = false
                    },
                    modifier = Modifier.testTag("confirm_cancel_order_button"),
                ) { Text("تأكيد الإلغاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("تراجع") }
            },
        )
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("قيّم تجربتك") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s ->
                            FilterChip(
                                selected = rating == s,
                                onClick = { rating = s },
                                label = { Text("$s ★") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("تعليق اختياري") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(order.id, rating, comment)
                    showReviewDialog = false
                    comment = ""
                }) { Text("إرسال التقييم") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("إلغاء") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("live_tracking_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "تتبع الطلب الحي",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "#${order.id} • ${order.storeName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onRefresh(order.id) },
                        modifier = Modifier.testTag("live_tracking_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث الموقع الآن")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    LiveSyncStatusBanner(
                        status = order.status,
                        isFinished = isFinished,
                        isFirestoreLive = isFirestoreLive,
                        secondsSinceUpdate = secondsSinceUpdate,
                        prepMinutes = order.prepMinutes,
                    )
                }

                item {
                    InteractiveTrackingMap(
                        storeLat = order.storeLat,
                        storeLng = order.storeLng,
                        customerLat = order.customerLat,
                        customerLng = order.customerLng,
                        driverLat = order.driverLat,
                        driverLng = order.driverLng,
                        storeLabel = order.storeName,
                        customerLabel = order.deliveryAddress,
                        focus = focus,
                        zoom = zoom,
                        isDelivering = order.status in setOf("DRIVER_ASSIGNED", "PICKED_UP", "ON_THE_WAY"),
                        onZoomIn = { zoom = (zoom + 1).coerceAtMost(18) },
                        onZoomOut = { zoom = (zoom - 1).coerceAtLeast(11) },
                        onFocusChange = { focus = it },
                        onOpenExternalMap = {
                            val targetLat = if (GeoUtils.hasValidCoord(order.driverLat, order.driverLng)) order.driverLat else order.storeLat
                            val targetLng = if (GeoUtils.hasValidCoord(order.driverLat, order.driverLng)) order.driverLng else order.storeLng
                            GeoUtils.openExternalNavigation(context, targetLat, targetLng, order.storeName)
                        },
                    )
                }

                if (activeStep >= 0) {
                    item {
                        OrderProgressStepperCard(activeStep = activeStep, status = order.status)
                    }
                }

                if (order.driverName.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(WaselBrandColors.DriverContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.DeliveryDining,
                                        contentDescription = "مندوب التوصيل",
                                        tint = WaselBrandColors.DriverPrimary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("المندوب: ${order.driverName}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (order.driverPhone.isNotBlank()) order.driverPhone else "تم تعيين المندوب للطلب",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (order.driverPhone.isNotBlank()) {
                                    IconButton(
                                        onClick = { GeoUtils.openDialer(context, order.driverPhone) },
                                        modifier = Modifier.testTag("call_driver_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = "اتصال بالمندوب",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ملخص الفاتورة والأصناف", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${orderItems.sumOf { it.qty }} منتج • الإجمالي ${GeoUtils.formatCurrency(order.total)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { receiptExpanded = !receiptExpanded },
                                    modifier = Modifier.testTag("toggle_receipt_button"),
                                ) {
                                    Icon(
                                        if (receiptExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (receiptExpanded) "إخفاء التفاصيل" else "عرض التفاصيل",
                                    )
                                }
                            }
                            AnimatedVisibility(visible = receiptExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    orderItems.forEach { entry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "${entry.qty}× ${entry.name}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                GeoUtils.formatCurrency(entry.unitPrice * entry.qty),
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                    }
                                    if (order.discount > 0.0) {
                                        Text(
                                            "الخصم: -${GeoUtils.formatCurrency(order.discount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = WaselBrandColors.Success,
                                        )
                                    }
                                    Text(
                                        "رسوم التوصيل: ${GeoUtils.formatCurrency(order.deliveryFee)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("سجل مراحل الطلب", style = MaterialTheme.typography.titleMedium)
                            OrderTimeline(tracking.history)
                        }
                    }
                }

                if (order.status == "PENDING") {
                    item {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cancel_order_button"),
                        ) {
                            Text("إلغاء الطلب")
                        }
                    }
                } else if (order.status == "DELIVERED") {
                    item {
                        Button(
                            onClick = { showReviewDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rate_delivered_order_button"),
                        ) {
                            Text("قيّم تجربتك الآن")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSyncStatusBanner(
    status: String,
    isFinished: Boolean,
    isFirestoreLive: Boolean,
    secondsSinceUpdate: Int,
    prepMinutes: Int,
) {
    val pulse = rememberInfiniteTransition(label = "liveDot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "dotAlpha",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (isFinished) 0.7f else dotAlpha)),
                        )
                        Text(
                            text = if (isFinished) "حالة الطلب النهائية"
                            else if (isFirestoreLive) "بث مباشر لحظي (Firestore)"
                            else "تحديث حي تلقائي",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                    Text(
                        text = GeoUtils.statusLabelAr(status),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!isFinished) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = "آخر تحديث",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = buildString {
                                    append(if (secondsSinceUpdate <= 2) "محدّث الآن" else "آخر تحديث قبل ${secondsSinceUpdate} ث")
                                    if (prepMinutes > 0 && status in setOf("ACCEPTED", "PREPARING")) {
                                        append(" • تجهيز ~${prepMinutes} د")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
                StatusPill(status = status)
            }
        }
    }
}

@Composable
private fun InteractiveTrackingMap(
    storeLat: Double,
    storeLng: Double,
    customerLat: Double,
    customerLng: Double,
    driverLat: Double,
    driverLng: Double,
    storeLabel: String,
    customerLabel: String,
    focus: MapFocusTarget,
    zoom: Int,
    isDelivering: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFocusChange: (MapFocusTarget) -> Unit,
    onOpenExternalMap: () -> Unit,
) {
    val hasDriver = GeoUtils.hasValidCoord(driverLat, driverLng)
    val hasStore = GeoUtils.hasValidCoord(storeLat, storeLng)
    val hasCustomer = GeoUtils.hasValidCoord(customerLat, customerLng)

    val targetLat = when (focus) {
        MapFocusTarget.DRIVER -> if (hasDriver) driverLat else storeLat
        MapFocusTarget.STORE -> if (hasStore) storeLat else customerLat
        MapFocusTarget.CUSTOMER -> if (hasCustomer) customerLat else storeLat
        MapFocusTarget.ROUTE -> when {
            hasStore && hasCustomer -> (storeLat + customerLat) / 2.0
            hasDriver -> driverLat
            hasStore -> storeLat
            hasCustomer -> customerLat
            else -> 30.0444
        }
    }.takeIf { it != 0.0 } ?: 30.0444

    val targetLng = when (focus) {
        MapFocusTarget.DRIVER -> if (hasDriver) driverLng else storeLng
        MapFocusTarget.STORE -> if (hasStore) storeLng else customerLng
        MapFocusTarget.CUSTOMER -> if (hasCustomer) customerLng else storeLng
        MapFocusTarget.ROUTE -> when {
            hasStore && hasCustomer -> (storeLng + customerLng) / 2.0
            hasDriver -> driverLng
            hasStore -> storeLng
            hasCustomer -> customerLng
            else -> 31.2357
        }
    }.takeIf { it != 0.0 } ?: 31.2357

    // Smoothly animate camera center & live driver marker coordinates
    val animCenterLat by animateFloatAsState(
        targetValue = targetLat.toFloat(),
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.85f),
        label = "animCenterLat",
    )
    val animCenterLng by animateFloatAsState(
        targetValue = targetLng.toFloat(),
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.85f),
        label = "animCenterLng",
    )
    val animDriverLat by animateFloatAsState(
        targetValue = (if (hasDriver) driverLat else if (hasStore) storeLat else targetLat).toFloat(),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "animDriverLat",
    )
    val animDriverLng by animateFloatAsState(
        targetValue = (if (hasDriver) driverLng else if (hasStore) storeLng else targetLng).toFloat(),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "animDriverLng",
    )

    val n = (1 shl zoom).toDouble()
    val tileX = floor((animCenterLng + 180.0) / 360.0 * n).toInt().coerceIn(0, (1 shl zoom) - 1)
    val latRad = Math.toRadians(animCenterLat.toDouble().coerceIn(-85.0, 85.0))
    val tileY = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
        .coerceIn(0, (1 shl zoom) - 1)
    val tileUrl = "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"

    val distKm = when {
        hasDriver && hasCustomer -> GeoUtils.distanceKm(driverLat, driverLng, customerLat, customerLng)
        hasStore && hasCustomer -> GeoUtils.distanceKm(storeLat, storeLng, customerLat, customerLng)
        else -> 0.0
    }
    val etaMin = GeoUtils.estimateEtaMinutes(distKm)

    val pulse = rememberInfiniteTransition(label = "driverBeacon")
    val beaconRadius by pulse.animateFloat(
        initialValue = 16f,
        targetValue = 42f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Restart),
        label = "beaconRadius",
    )
    val beaconAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Restart),
        label = "beaconAlpha",
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("interactive_tracking_map_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(Color(0xFFE7ECF2)),
            ) {
                AsyncImage(
                    model = tileUrl,
                    contentDescription = "خريطة التتبع الحية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val (centerWX, centerWY) = latLngToWorldXY(animCenterLat.toDouble(), animCenterLng.toDouble(), zoom)

                    fun project(lat: Double, lng: Double, fallbackX: Float, fallbackY: Float): Offset {
                        if (!GeoUtils.hasValidCoord(lat, lng)) return Offset(fallbackX, fallbackY)
                        val (wx, wy) = latLngToWorldXY(lat, lng, zoom)
                        val sx = (size.width / 2f) + (wx - centerWX).toFloat()
                        val sy = (size.height / 2f) + (wy - centerWY).toFloat()
                        return Offset(
                            x = sx.coerceIn(28f, size.width - 28f),
                            y = sy.coerceIn(28f, size.height - 28f),
                        )
                    }

                    val storePt = project(storeLat, storeLng, size.width * 0.22f, size.height * 0.68f)
                    val custPt = project(customerLat, customerLng, size.width * 0.78f, size.height * 0.28f)
                    val drvPt = if (hasDriver) {
                        project(animDriverLat.toDouble(), animDriverLng.toDouble(), size.width * 0.50f, size.height * 0.48f)
                    } else storePt

                    // Planned route (store -> customer)
                    drawLine(
                        color = Color(0xFF1D4ED8).copy(alpha = 0.55f),
                        start = storePt,
                        end = custPt,
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                    )

                    // Completed segment (store -> driver)
                    if (hasDriver) {
                        drawLine(
                            color = WaselBrandColors.DriverPrimary,
                            start = storePt,
                            end = drvPt,
                            strokeWidth = 8f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Store marker
                    drawCircle(color = Color(0xFF1D4ED8), radius = 15f, center = storePt)
                    drawCircle(color = Color.White, radius = 6f, center = storePt)

                    // Customer destination marker
                    drawCircle(color = WaselBrandColors.Danger, radius = 15f, center = custPt)
                    drawCircle(color = Color.White, radius = 6f, center = custPt)

                    // Live animated driver marker with pulsing halo
                    if (hasDriver) {
                        if (isDelivering) {
                            drawCircle(
                                color = WaselBrandColors.DriverPrimary.copy(alpha = beaconAlpha),
                                radius = beaconRadius,
                                center = drvPt,
                            )
                        }
                        drawCircle(color = Color.White, radius = 18f, center = drvPt)
                        drawCircle(color = WaselBrandColors.DriverPrimary, radius = 14f, center = drvPt)
                        drawCircle(color = Color.White, radius = 5f, center = drvPt)
                    }
                }

                // Map controls (zoom + external maps) — unsized IconButtons preserve 48.dp touch target
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = onZoomIn,
                        modifier = Modifier.testTag("map_zoom_in_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "تكبير")
                    }
                    FilledTonalIconButton(
                        onClick = onZoomOut,
                        modifier = Modifier.testTag("map_zoom_out_button"),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "تصغير")
                    }
                    FilledTonalIconButton(
                        onClick = onOpenExternalMap,
                        modifier = Modifier.testTag("map_open_external_button"),
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = "فتح في تطبيق الخرائط")
                    }
                }

                // ETA + Distance floating pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = "المسافة المتبقية",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (distKm > 0.0) {
                                String.format(Locale.US, "%.1f كم • حوالي %d د", distKm, etaMin)
                            } else {
                                "بانتظار إحداثيات GPS حية"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Camera focus chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = focus == MapFocusTarget.ROUTE,
                    onClick = { onFocusChange(MapFocusTarget.ROUTE) },
                    label = { Text("المسار الكامل") },
                    modifier = Modifier.testTag("focus_route_chip"),
                )
                FilterChip(
                    selected = focus == MapFocusTarget.DRIVER,
                    onClick = { onFocusChange(MapFocusTarget.DRIVER) },
                    leadingIcon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("المندوب") },
                    modifier = Modifier.testTag("focus_driver_chip"),
                )
                FilterChip(
                    selected = focus == MapFocusTarget.STORE,
                    onClick = { onFocusChange(MapFocusTarget.STORE) },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("المتجر") },
                    modifier = Modifier.testTag("focus_store_chip"),
                )
                FilterChip(
                    selected = focus == MapFocusTarget.CUSTOMER,
                    onClick = { onFocusChange(MapFocusTarget.CUSTOMER) },
                    leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("وجهتي") },
                    modifier = Modifier.testTag("focus_customer_chip"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "● $storeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF1D4ED8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "● $customerLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Danger,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun OrderProgressStepperCard(activeStep: Int, status: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("مسار تنفيذ الطلب", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = GeoUtils.statusLabelAr(status),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackingSteps.forEach { step ->
                    val done = step.index <= activeStep
                    val current = step.index == activeStep
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (current) 28.dp else 24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        current -> MaterialTheme.colorScheme.primary
                                        done -> WaselBrandColors.Success
                                        else -> MaterialTheme.colorScheme.outline
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = step.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            } else {
                                Text(
                                    "${step.index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                            color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
