package com.aistudio.wasel.merchant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.analytics.AnalyticsPeriod
import com.aistudio.wasel.core.analytics.RevenueMetric
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.firebase.FirebaseSyncCard
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.OrderBreakdownCard
import com.aistudio.wasel.core.ui.components.PeriodAndMetricControls
import com.aistudio.wasel.core.ui.components.RevenueBarChartCard
import com.aistudio.wasel.core.ui.components.SalesAnalyticsOverviewCards
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.components.TopProductsCard
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun MerchantOrdersTab(
    orders: List<OrderDto>,
    onAccept: (String, Int) -> Unit,
    onReject: (String, String) -> Unit,
    onPrepare: (String) -> Unit,
    onReady: (String) -> Unit,
) {
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0 All, 1 New, 2 Preparing, 3 Done
    var orderSearch by remember { mutableStateOf("") }
    var acceptTarget by remember { mutableStateOf<OrderDto?>(null) }
    var prepMinutesText by remember { mutableStateOf("20") }
    var rejectTarget by remember { mutableStateOf<OrderDto?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    val filtered = remember(orders, filterTab, orderSearch) {
        val q = orderSearch.trim()
        orders.filter { o ->
            val matchFilter = when (filterTab) {
                1 -> o.status == "PENDING"
                2 -> o.status in setOf("ACCEPTED", "PREPARING", "WAITING_FOR_DRIVER", "READY", "DRIVER_ASSIGNED", "PICKED_UP", "ON_THE_WAY")
                3 -> o.status in setOf("DELIVERED", "CANCELLED")
                else -> true
            }
            val matchQ = q.isEmpty() ||
                o.id.contains(q, ignoreCase = true) ||
                o.customerName.contains(q, ignoreCase = true) ||
                o.customerPhone.contains(q, ignoreCase = true)
            matchFilter && matchQ
        }
    }

    if (acceptTarget != null) {
        AlertDialog(
            onDismissRequest = { acceptTarget = null },
            title = { Text("قبول الطلب #${acceptTarget!!.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("15", "20", "30", "45", "60").forEach { mins ->
                            FilterChip(
                                selected = prepMinutesText == mins,
                                onClick = { prepMinutesText = mins },
                                label = { Text("$mins د") },
                                modifier = Modifier.testTag("prep_chip_$mins"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = prepMinutesText,
                        onValueChange = { prepMinutesText = it.filter(Char::isDigit) },
                        label = { Text("وقت التجهيز المتوقع (بالدقائق)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mins = prepMinutesText.toIntOrNull()?.coerceIn(5, 180) ?: 20
                    onAccept(acceptTarget!!.id, mins)
                    acceptTarget = null
                }) { Text("قبول") }
            },
            dismissButton = { TextButton(onClick = { acceptTarget = null }) { Text("إلغاء") } },
        )
    }

    if (rejectTarget != null) {
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("رفض الطلب #${rejectTarget!!.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("نفذت الكمية", "ضغط طلبات", "إغلاق مؤقت").forEach { preset ->
                            FilterChip(
                                selected = rejectReason == preset,
                                onClick = { rejectReason = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("سبب الرفض") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReject(rejectTarget!!.id, rejectReason)
                    rejectTarget = null
                    rejectReason = ""
                }) { Text("تأكيد الرفض") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("إلغاء") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = orderSearch,
                onValueChange = { orderSearch = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                placeholder = { Text("ابحث برقم الطلب أو اسم العميل أو الهاتف...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("merchant_order_search"),
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val pendingCount = orders.count { it.status == "PENDING" }
                FilterChip(selected = filterTab == 0, onClick = { filterTab = 0 }, label = { Text("الكل (${orders.size})") })
                FilterChip(selected = filterTab == 1, onClick = { filterTab = 1 }, label = { Text("جديدة ($pendingCount)") })
                FilterChip(selected = filterTab == 2, onClick = { filterTab = 2 }, label = { Text("قيد التنفيذ") })
                FilterChip(selected = filterTab == 3, onClick = { filterTab = 3 }, label = { Text("مكتملة") })
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد طلبات ضمن هذا الفلتر",
                    subtitle = "ستظهر الطلبات الجديدة فور إرسالها من تطبيق العملاء.",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val itemsList = remember(order.itemsJson) { SalesAnalyticsEngine.parseOrderItems(order.itemsJson) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("#${order.id}", style = MaterialTheme.typography.titleMedium)
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            val cm = context.getSystemService(ClipboardManager::class.java)
                                            cm?.setPrimaryClip(ClipData.newPlainText("order_id", order.id))
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_order_${order.id}"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ رقم الطلب", tint = WaselBrandColors.Muted)
                                }
                            }
                            StatusPill(order.status)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("العميل: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                                Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (order.customerPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { GeoUtils.openDialer(context, order.customerPhone) },
                                    modifier = Modifier.testTag("merchant_call_customer_${order.id}"),
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "اتصال بالعميل", tint = WaselBrandColors.MerchantPrimary)
                                }
                            }
                        }
                        if (order.notes.isNotBlank()) {
                            Text(
                                "ملاحظات العميل: ${order.notes}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WaselBrandColors.Warning,
                            )
                        }
                        if (order.prepMinutes > 0 && order.status in setOf("ACCEPTED", "PREPARING")) {
                            Text(
                                "وقت التجهيز المحدد: ${order.prepMinutes} دقيقة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (itemsList.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    itemsList.forEach { item ->
                                        Text(
                                            "${item.qty}× ${item.name} — ${GeoUtils.formatCurrency(item.unitPrice * item.qty)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            "الإجمالي: ${GeoUtils.formatCurrency(order.total)} • صافي المتجر: ${GeoUtils.formatCurrency(order.vendorNet)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (order.status) {
                                "PENDING" -> {
                                    Button(
                                        onClick = { acceptTarget = order },
                                        modifier = Modifier.testTag("accept_order_${order.id}"),
                                    ) { Text("قبول") }
                                    OutlinedButton(
                                        onClick = { rejectTarget = order },
                                        modifier = Modifier.testTag("reject_order_${order.id}"),
                                    ) { Text("رفض") }
                                }
                                "ACCEPTED" -> {
                                    Button(
                                        onClick = { onPrepare(order.id) },
                                        modifier = Modifier.testTag("prepare_order_${order.id}"),
                                    ) { Text("بدء التجهيز") }
                                    OutlinedButton(
                                        onClick = { onReady(order.id) },
                                        modifier = Modifier.testTag("ready_order_${order.id}"),
                                    ) { Text("جاهز للمندوب") }
                                }
                                "PREPARING" -> {
                                    Button(
                                        onClick = { onReady(order.id) },
                                        modifier = Modifier.testTag("ready_order_${order.id}"),
                                    ) { Text("جاهز وطلب مندوب") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantReportsTab(
    state: MerchantUiState,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(AnalyticsPeriod.WEEK) }
    var metric by remember { mutableStateOf(RevenueMetric.GROSS) }
    val analytics = remember(state.orders, period) {
        SalesAnalyticsEngine.computeMerchantAnalytics(state.orders, period)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("تحليلات المبيعات والإيرادات", style = MaterialTheme.typography.titleLarge)
                Text(
                    "تُحسب مباشرة من الطلبات الفعلية وسجل المحاسبة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            PeriodAndMetricControls(
                selectedPeriod = period,
                onPeriodSelected = { period = it },
                selectedMetric = metric,
                onMetricSelected = { metric = it },
            )
        }
        item {
            RevenueBarChartCard(
                title = "منحنى ${metric.labelAr}",
                subtitle = "الفترة: ${period.labelAr} • اضغط على أي تاريخ لعرض التفاصيل",
                points = analytics.dailySeries,
                metric = metric,
                accentColor = when (metric) {
                    RevenueMetric.GROSS -> WaselBrandColors.BrandOrange
                    RevenueMetric.NET -> WaselBrandColors.Success
                    RevenueMetric.ORDERS -> WaselBrandColors.BrandOrangeDeep
                },
            )
        }
        item { SalesAnalyticsOverviewCards(analytics) }
        item { OrderBreakdownCard(analytics.statusBreakdown) }
        item { TopProductsCard(analytics.topProducts) }
        item {
            Card(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إجمالي السجل المحاسبي المعتمد", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "مبيعات: ${GeoUtils.formatCurrency(state.report.grossSales)} • عمولات: ${GeoUtils.formatCurrency(state.report.totalCommission)} • صافي: ${GeoUtils.formatCurrency(state.report.netEarnings)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            val storeName = state.selectedStore?.nameAr.orEmpty().ifBlank { "متجر واصل" }
                            val topText = analytics.topProducts.take(5).joinToString("\n") {
                                "- ${it.name}: ${it.quantity}× (${GeoUtils.formatCurrency(it.revenue)})"
                            }
                            val summary = buildString {
                                appendLine("تقرير مبيعات $storeName (${period.labelAr})")
                                appendLine("إجمالي المبيعات: ${GeoUtils.formatCurrency(state.report.grossSales)}")
                                appendLine("عمولات المنصة: ${GeoUtils.formatCurrency(state.report.totalCommission)}")
                                appendLine("صافي الأرباح: ${GeoUtils.formatCurrency(state.report.netEarnings)}")
                                appendLine("الطلبات المكتملة: ${state.report.deliveredOrders}")
                                if (topText.isNotBlank()) {
                                    appendLine("\nالأكثر مبيعاً:")
                                    appendLine(topText)
                                }
                            }
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "تقرير مبيعات $storeName")
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة وتصدير التقرير"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("share_merchant_report_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة / تصدير التقرير")
                    }
                }
            }
        }
        item {
            FirebaseSyncCard(role = "MERCHANT")
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_logout_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج")
                Text("  تسجيل الخروج")
            }
        }
    }
}
