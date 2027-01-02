package com.aistudio.wasel.merchant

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.R as CoreR
import com.aistudio.wasel.core.analytics.AnalyticsPeriod
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.Wasel3DIconBadge
import com.aistudio.wasel.core.ui.components.Wasel3DStatTile
import com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils
import java.util.Locale

private fun merchantFoodFallback(index: Int): Int = when (index % 3) {
    0 -> CoreR.drawable.img_food_burger
    1 -> CoreR.drawable.img_food_shawarma
    else -> CoreR.drawable.img_food_pizza
}

@Composable
fun MerchantHomeDashboard(
    state: MerchantUiState,
    onRefresh: () -> Unit,
    onSelectStore: (com.aistudio.wasel.core.model.StoreDto) -> Unit = {},
    onOpenOrders: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenAddProduct: () -> Unit = onOpenProducts,
    onOpenLowStock: () -> Unit = onOpenProducts,
    onOpenReports: () -> Unit,
    onToggleProductAvailable: (String, Boolean) -> Unit,
    onDismissError: () -> Unit,
) {
    val store = state.selectedStore
    val pendingCount = state.orders.count { it.status == "PENDING" }
    val lowStockCount = state.products.count { it.stock <= 5 }
    val activeProductsCount = state.products.count { it.isAvailable }
    var storeMenuExpanded by remember { mutableStateOf(false) }
    val todaySales = remember(state.orders, state.report) {
        val deliveredOrdersSum = state.orders.filter { it.status != "CANCELLED" }.sumOf { it.total }
        if (deliveredOrdersSum > 0.0) deliveredOrdersSum else state.report.grossSales
    }
    val analytics = remember(state.orders) {
        SalesAnalyticsEngine.computeMerchantAnalytics(state.orders, AnalyticsPeriod.WEEK)
    }
    val previewMode = LocalInspectionMode.current
    val heroPainter = if (previewMode) painterResource(CoreR.drawable.img_merchant_hero) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // === TOP STORE HEADER ===
        item {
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = "المتجر", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Box {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { if (state.stores.isNotEmpty()) storeMenuExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("merchant_store_switcher"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = store?.nameAr?.ifBlank { "متجري" } ?: (state.user?.name?.ifBlank { "لوحة التاجر" } ?: "لوحة التاجر"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WaselBrandColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "موثق",
                                        tint = WaselBrandColors.BrandOrange,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    if (state.stores.size > 1) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "تبديل المتجر",
                                            tint = WaselBrandColors.Ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (store?.isOpen != false) WaselBrandColors.Success else WaselBrandColors.Danger),
                                    )
                                    Text(
                                        text = if (store == null) "بانتظار إنشاء متجر" else if (store.isOpen) "متجرك • مفتوح الآن" else "متجرك • مغلق",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (store?.isOpen != false) WaselBrandColors.Success else WaselBrandColors.Danger,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = storeMenuExpanded,
                                onDismissRequest = { storeMenuExpanded = false },
                            ) {
                                state.stores.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st.nameAr, fontWeight = if (st.id == store?.id) FontWeight.Bold else FontWeight.Normal) },
                                        onClick = {
                                            onSelectStore(st)
                                            storeMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WaselBrandColors.SurfaceHighlight,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, WaselBrandColors.Border),
                        ) {
                            IconButton(
                                onClick = onOpenOrders,
                                modifier = Modifier.testTag("merchant_header_notif"),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(Icons.Rounded.NotificationsNone, contentDescription = "التنبيهات", tint = WaselBrandColors.Ink)
                                    if (pendingCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(WaselBrandColors.BrandOrange),
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WaselBrandColors.SurfaceHighlight,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, WaselBrandColors.Border),
                        ) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("merchant_refresh_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = WaselBrandColors.Ink)
                            }
                        }
                    }
                }
            }
        }

        state.errorMessage?.let { msg ->
            item {
                ErrorBanner(message = msg, onDismiss = onDismissError, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }

        // === SOFT PEACH WELCOME BANNER ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(106.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenReports),
            ) {
                AsyncImage(
                    model = CoreR.drawable.img_merchant_hero,
                    contentDescription = "ملخص أداء متجرك",
                    placeholder = heroPainter,
                    error = heroPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرحباً بك 👋",
                            style = MaterialTheme.typography.headlineSmall,
                            color = WaselBrandColors.Ink,
                        )
                        Text(
                            text = "إليك ملخص أداء متجرك اليوم",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaselBrandColors.Ink.copy(alpha = 0.8f),
                        )
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "عرض التقرير",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaselBrandColors.BrandOrange,
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = WaselBrandColors.BrandOrange,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // === 3 KPI CARDS ROW ===
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MerchantKpiCard(
                    title = "مبيعات اليوم",
                    value = String.format(Locale.US, "%.0f", todaySales),
                    subText = "ج.م",
                    icon = Icons.Rounded.Payments,
                    badge = if (state.report.deliveredOrders > 0) "${state.report.deliveredOrders} مكتمل" else "مباشر",
                    modifier = Modifier.weight(1f),
                )
                MerchantKpiCard(
                    title = "الطلبات",
                    value = "${state.orders.size}",
                    subText = if (pendingCount > 0) "$pendingCount جديد" else "محدّث",
                    icon = Icons.Rounded.ShoppingBag,
                    badge = if (pendingCount > 0) "+$pendingCount" else "الكل",
                    modifier = Modifier.weight(1f),
                )
                MerchantKpiCard(
                    title = "منتجات نشطة",
                    value = "$activeProductsCount",
                    subText = "من أصل ${state.products.size}",
                    icon = Icons.Rounded.Inventory2,
                    badge = null,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // === QUICK ACTIONS ===
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MerchantSectionHeader(title = "إجراءات سريعة", actionLabel = "عرض الكل", onAction = onOpenProducts)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuickActionTile(
                        label = "إضافة منتج",
                        icon = Icons.Rounded.Add,
                        filled = true,
                        onClick = onOpenAddProduct,
                        tag = "quick_add_product",
                    )
                    QuickActionTile(
                        label = "الطلبات المستلمة",
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                        badgeCount = pendingCount,
                        onClick = onOpenOrders,
                        tag = "quick_orders",
                    )
                    QuickActionTile(
                        label = "إدارة المخزون",
                        icon = Icons.Rounded.Inventory2,
                        badgeCount = lowStockCount,
                        onClick = if (lowStockCount > 0) onOpenLowStock else onOpenProducts,
                        tag = "quick_products",
                    )
                    QuickActionTile(
                        label = "التقارير",
                        icon = Icons.Rounded.BarChart,
                        onClick = onOpenReports,
                        tag = "quick_reports",
                    )
                }
            }
        }

        if (lowStockCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenLowStock)
                        .testTag("merchant_low_stock_alert"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFB45309))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "تنبيه المخزون المنخفض",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E),
                            )
                            Text(
                                "يوجد $lowStockCount منتجات بكمية 5 أو أقل — اضغط للمراجعة",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB45309),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = Color(0xFFB45309))
                    }
                }
            }
        }

        // === SALES STATISTICS CHART CARD ===
        item {
            val series = analytics.dailySeries
            val maxVal = (series.maxOfOrNull { it.grossSales } ?: 0.0).coerceAtLeast(1.0)
            val peakIdx = series.indices.maxByOrNull { series[it].grossSales } ?: 0
            val peakVal = series.getOrNull(peakIdx)?.grossSales ?: 0.0

            Wasel3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                elevation = 6.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("إحصائيات المبيعات", style = MaterialTheme.typography.titleMedium, color = WaselBrandColors.Ink)
                        Surface(
                            color = WaselBrandColors.BrandPeach,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, WaselBrandColors.Border),
                            modifier = Modifier.clickable(onClick = onOpenReports),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("آخر 7 أيام", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Ink)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    if (peakVal > 0.0) {
                        Surface(
                            color = WaselBrandColors.SurfaceHighlight,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.6f)),
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = "الأعلى: ${GeoUtils.formatCurrency(peakVal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WaselBrandColors.BrandOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (series.isEmpty() || peakVal <= 0.0) {
                        Text(
                            text = "ستظهر أعمدة المبيعات والمنحنى التفاعلي فور استقبال أول طلب مكتمل.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaselBrandColors.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                        ) {
                            val count = series.size.coerceAtLeast(1)
                            val slotW = size.width / count
                            val barW = (slotW * 0.44f).coerceAtMost(28.dp.toPx())
                            val bottomY = size.height - 6.dp.toPx()
                            val usableH = bottomY - 12.dp.toPx()

                            val centers = mutableListOf<Offset>()
                            series.forEachIndexed { idx, pt ->
                                val ratio = (pt.grossSales / maxVal).toFloat().coerceIn(0.06f, 1f)
                                val barH = usableH * ratio
                                val x = idx * slotW + (slotW - barW) / 2f
                                val y = bottomY - barH
                                centers.add(Offset(x + barW / 2f, y))
                                val brush = if (idx == peakIdx) {
                                    Brush.verticalGradient(listOf(WaselBrandColors.BrandOrangeDeep, WaselBrandColors.BrandOrangeBright))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFFFFB07C), Color(0xFFFFD8BD)))
                                }
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(x, y),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                )
                            }

                            if (centers.size >= 2) {
                                val path = Path().apply {
                                    moveTo(centers.first().x, centers.first().y)
                                    for (i in 1 until centers.size) {
                                        val prev = centers[i - 1]
                                        val curr = centers[i]
                                        val midX = (prev.x + curr.x) / 2f
                                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = WaselBrandColors.BrandOrange.copy(alpha = 0.65f),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                                    ),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            series.forEach { pt ->
                                Text(pt.label, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted)
                            }
                        }
                    }
                }
            }
        }

        // === INCOMING ORDERS PREVIEW ===
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                MerchantSectionHeader(title = "الطلبات المستلمة", actionLabel = "عرض الكل", onAction = onOpenOrders)
            }
        }
        if (state.orders.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "لا توجد طلبات واردة حالياً",
                        subtitle = "ستظهر الطلبات الجديدة هنا فور إرسالها من تطبيق العميل.",
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                    )
                }
            }
        } else {
            itemsIndexed(state.orders.take(3), key = { _, o -> "dash_${o.id}" }) { _, order ->
                CompactMerchantOrderRow(
                    order = order,
                    onClick = onOpenOrders,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // === MY PRODUCTS PREVIEW ===
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                MerchantSectionHeader(title = "منتجاتي", actionLabel = "إدارة المنتجات", onAction = onOpenProducts)
            }
        }
        if (state.products.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "لم تضف منتجات بعد",
                        subtitle = "اضغط إضافة منتج لبدء عرض قائمتك للعملاء.",
                        icon = Icons.Rounded.Inventory2,
                    )
                }
            }
        } else {
            itemsIndexed(state.products.take(3), key = { _, p -> "prod_dash_${p.id}" }) { idx, prod ->
                CompactMerchantProductRow(
                    product = prod,
                    index = idx,
                    onEdit = onOpenProducts,
                    onToggleAvailable = { onToggleProductAvailable(prod.id, !prod.isAvailable) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun MerchantKpiCard(
    title: String,
    value: String,
    subText: String,
    icon: ImageVector,
    badge: String?,
    modifier: Modifier = Modifier,
) {
    Wasel3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(WaselBrandColors.BrandPeach),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = WaselBrandColors.BrandOrange, modifier = Modifier.size(16.dp))
                }
            }
            Text(value, style = MaterialTheme.typography.titleLarge, color = WaselBrandColors.Ink, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(subText, style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted, maxLines = 1)
                if (badge != null) {
                    Surface(color = WaselBrandColors.SuccessContainer, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = WaselBrandColors.Success,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    filled: Boolean = false,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    tag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(78.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (filled) WaselBrandColors.BrandOrange else WaselBrandColors.SurfaceHighlight,
                shadowElevation = if (filled) 6.dp else 4.dp,
                border = if (filled) BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)) else BorderStroke(1.5.dp, WaselBrandColors.BrandOrange.copy(alpha = 0.55f)),
                modifier = Modifier.size(58.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (filled) Color.White else WaselBrandColors.BrandOrange,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(WaselBrandColors.BrandOrange)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text("$badgeCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WaselBrandColors.Ink,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun MerchantSectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = WaselBrandColors.Ink, fontWeight = FontWeight.Bold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = WaselBrandColors.BrandOrange)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = WaselBrandColors.BrandOrange, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CompactMerchantOrderRow(order: OrderDto, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val parsed = remember(order.itemsJson) { SalesAnalyticsEngine.parseOrderItems(order.itemsJson) }
    val headline = parsed.firstOrNull()?.let { "${it.qty}× ${it.name}" } ?: order.customerName
    val isNew = order.status == "PENDING"
    Wasel3DCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = WaselBrandColors.BrandPeach, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "#${order.id.takeLast(4)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WaselBrandColors.BrandOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(headline, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "${order.deliveryAddress} • ${GeoUtils.formatCurrency(order.total)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = if (isNew) WaselBrandColors.BrandPeach else WaselBrandColors.SuccessContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (isNew) WaselBrandColors.BrandOrange else WaselBrandColors.Success,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isNew) "طلب جديد" else GeoUtils.statusLabelAr(order.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNew) WaselBrandColors.BrandOrange else WaselBrandColors.Success,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = WaselBrandColors.Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CompactMerchantProductRow(
    product: ProductDto,
    index: Int,
    onEdit: () -> Unit,
    onToggleAvailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewMode = LocalInspectionMode.current
    val fallbackRes = merchantFoodFallback(index)
    val previewPainter = if (previewMode) painterResource(fallbackRes) else null

    Wasel3DCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                model = product.imageUrl.ifBlank { fallbackRes },
                contentDescription = product.nameAr,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(product.nameAr, style = MaterialTheme.typography.titleSmall, color = WaselBrandColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier.size(7.dp).clip(CircleShape).background(if (product.isAvailable) WaselBrandColors.Success else WaselBrandColors.Danger),
                    )
                    Text(
                        text = if (product.isAvailable) "متوفر" else "غير متوفر",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.isAvailable) WaselBrandColors.Success else WaselBrandColors.Danger,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    GeoUtils.formatCurrency(product.price),
                    style = MaterialTheme.typography.titleSmall,
                    color = WaselBrandColors.BrandOrange,
                    fontWeight = FontWeight.Bold,
                )
                Text("المخزون: ${product.stock}", style = MaterialTheme.typography.labelSmall, color = WaselBrandColors.Muted)
            }
            Switch(
                checked = product.isAvailable,
                onCheckedChange = { onToggleAvailable() },
                colors = SwitchDefaults.colors(checkedTrackColor = WaselBrandColors.BrandOrange),
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = WaselBrandColors.Ink, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun MerchantAccountTab(state: MerchantUiState, onLogout: () -> Unit) {
    val store = state.selectedStore
    val activeProductsCount = state.products.count { it.isAvailable }
    val totalProductsCount = state.products.size
    val pendingOrdersCount = state.orders.count { it.status in setOf("PENDING", "ACCEPTED", "PREPARING") }
    val storeName = store?.nameAr.orEmpty().ifBlank { "متجرك على واصل" }
    val ownerName = state.user?.name.orEmpty().ifBlank { "صاحب المتجر" }
    val commissionLabel = if ((store?.commissionPercent ?: -1.0) >= 0.0) {
        "${String.format(Locale.US, "%.1f", store?.commissionPercent ?: 0.0)}%"
    } else {
        "حسب خطة المنصة"
    }
    val deliveryTypeAr = when (store?.deliveryType?.uppercase()) {
        "SELF", "MERCHANT" -> "توصيل ذاتي للمتجر"
        else -> "توصيل عبر مندوبي واصل"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 3D Store Identity Header Card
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
                        Wasel3DIconBadge(
                            icon = Icons.Rounded.Storefront,
                            contentDescription = storeName,
                            accentColor = WaselBrandColors.BrandOrange,
                            size = 60.dp,
                            iconSize = 30.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = storeName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WaselBrandColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (store?.status == "APPROVED") {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "متجر موثق",
                                        tint = WaselBrandColors.VerifiedBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = "المالك: $ownerName",
                                style = MaterialTheme.typography.bodySmall,
                                color = WaselBrandColors.Muted,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = state.user?.email.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = WaselBrandColors.Muted,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(store?.status ?: "PENDING")
                        Surface(
                            color = if (store?.isOpen == true) WaselBrandColors.SuccessContainer else WaselBrandColors.WarningContainer,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (store?.isOpen == true) WaselBrandColors.Success.copy(alpha = 0.45f) else WaselBrandColors.Warning.copy(alpha = 0.45f),
                            ),
                        ) {
                            Text(
                                text = if (store?.isOpen == true) "المتجر مفتوح الآن" else "المتجر مغلق حالياً",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (store?.isOpen == true) WaselBrandColors.Success else WaselBrandColors.Warning,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            color = WaselBrandColors.BrandPeach,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "حساب تاجر",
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

        // 3D Merchant KPIs Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "المنتجات النشطة",
                    value = "$activeProductsCount",
                    icon = Icons.Rounded.Inventory2,
                    accentColor = WaselBrandColors.BrandOrange,
                    subtitle = "من أصل $totalProductsCount منتج",
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "طلبات المتجر",
                    value = "${state.orders.size}",
                    icon = Icons.Rounded.ShoppingBag,
                    accentColor = WaselBrandColors.Teal,
                    subtitle = "$pendingOrdersCount قيد التجهيز",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Wasel3DStatTile(
                    label = "تقييم المتجر",
                    value = String.format(Locale.US, "%.1f ★", store?.ratingAvg ?: 0.0),
                    icon = Icons.Rounded.Star,
                    accentColor = WaselBrandColors.Warning,
                    subtitle = "${store?.ratingCount ?: 0} تقييم",
                    modifier = Modifier.weight(1f),
                )
                Wasel3DStatTile(
                    label = "صافي المبيعات",
                    value = GeoUtils.formatCurrency(state.report.netEarnings),
                    icon = Icons.Rounded.Payments,
                    accentColor = WaselBrandColors.Success,
                    subtitle = "${state.report.deliveredOrders} طلب مسلم",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3D Store Details & Financial Card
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
                            icon = Icons.Rounded.BarChart,
                            accentColor = WaselBrandColors.BrandOrange,
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                        Text(
                            "بيانات المتجر والإعدادات التجارية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WaselBrandColors.Ink,
                        )
                    }
                    MerchantInfoRow("عنوان المتجر", store?.address.orEmpty().ifBlank { "غير محدد" })
                    MerchantInfoRow("هاتف المتجر", store?.phone.orEmpty().ifBlank { state.user?.phone.orEmpty().ifBlank { "—" } })
                    MerchantInfoRow("ساعات العمل", store?.openHours.orEmpty().ifBlank { "09:00 - 23:00" })
                    MerchantInfoRow("نوع التوصيل", deliveryTypeAr)
                    MerchantInfoRow("الحد الأدنى للطلب", GeoUtils.formatCurrency(store?.minOrder ?: 0.0))
                    MerchantInfoRow("نسبة العمولة", commissionLabel)
                    MerchantInfoRow("إجمالي المبيعات", GeoUtils.formatCurrency(state.report.grossSales))
                }
            }
        }

        item { FirebaseSyncCard(role = "MERCHANT") }

        item {
            Wasel3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_logout_button"),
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
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج", tint = WaselBrandColors.Danger)
                    Text("  تسجيل الخروج", color = WaselBrandColors.Danger, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MerchantInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = WaselBrandColors.Muted)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = WaselBrandColors.Ink,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
