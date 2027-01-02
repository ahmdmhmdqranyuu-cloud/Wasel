package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountingEngine
import com.example.data.LedgerEntry
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.ui.components.PhotoUploadButton
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselEmerald
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class VendorChartBucket(
    val label: String,
    val gross: Double,
    val net: Double,
    val orders: Int,
)

private data class TopItemStat(
    val name: String,
    val qty: Int,
    val revenue: Double,
)

@Composable
fun VendorSalesAnalyticsSection(
    storeId: String,
    storeOrders: List<MarketplaceOrder>,
    ledger: List<LedgerEntry>,
    workerBaseUrl: String,
    isRtl: Boolean,
    onUpdateImages: (storeId: String, logo: String?, cover: String?) -> Unit,
    onMessage: (String) -> Unit,
) {
    var periodDays by remember { mutableIntStateOf(7) } // 7, 30, 0 (all)
    var metricIdx by remember { mutableIntStateOf(0) } // 0 Gross, 1 Net, 2 Orders

    val computed = remember(storeOrders, ledger, periodDays) {
        val now = System.currentTimeMillis()
        val cutoff = if (periodDays > 0) startOfDay(now, -(periodDays - 1)) else Long.MIN_VALUE
        val scoped = storeOrders.filter {
            val ts = it.createdAt?.toDate()?.time ?: now
            ts >= cutoff
        }
        val delivered = scoped.filter { it.parsedStatus() == OrderStatus.DELIVERED }
        val cancelled = scoped.filter { it.parsedStatus() == OrderStatus.CANCELLED }
        val active = scoped.size - delivered.size - cancelled.size

        val gross = delivered.sumOf { it.subtotal } + ledger.filter {
            val ts = it.createdAt?.toDate()?.time ?: now
            ts >= cutoff
        }.sumOf { it.grossAmount }
        val commission = delivered.sumOf { it.commissionAmount }
        val net = delivered.sumOf { it.vendorNet }
        val aov = if (delivered.isNotEmpty()) delivered.sumOf { it.subtotal } / delivered.size else 0.0
        val completion = if (scoped.isNotEmpty()) ((delivered.size.toDouble() / scoped.size) * 100.0).roundToInt() else 0

        val series = if (periodDays == 1) {
            val hourSlots = listOf(9 to "9ص", 11 to "11ص", 13 to "1م", 15 to "3م", 17 to "5م", 19 to "7م", 21 to "9م", 23 to "11م")
            val hourBuckets = linkedMapOf<Int, MutableList<MarketplaceOrder>>()
            hourSlots.forEach { (h, _) -> hourBuckets[h] = mutableListOf() }
            val cal = Calendar.getInstance()
            delivered.forEach { order ->
                val ts = order.createdAt?.toDate()?.time ?: now
                cal.timeInMillis = ts
                val hr = cal.get(Calendar.HOUR_OF_DAY)
                val slot = hourSlots.minByOrNull { kotlin.math.abs(it.first - hr) }?.first ?: 13
                hourBuckets[slot]?.add(order)
            }
            hourSlots.map { (h, lbl) ->
                val group = hourBuckets[h].orEmpty()
                VendorChartBucket(
                    label = lbl,
                    gross = group.sumOf { it.subtotal },
                    net = group.sumOf { it.vendorNet },
                    orders = group.size,
                )
            }
        } else {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val lblFmt = SimpleDateFormat("d/M", Locale.US)
            val span = if (periodDays == 30) 30 else 7
            val step = if (periodDays == 30) 3 else 1
            val buckets = linkedMapOf<String, MutableList<MarketplaceOrder>>()
            for (offset in (span - 1) downTo 0 step step) {
                buckets[keyFmt.format(Date(startOfDay(now, -offset)))] = mutableListOf()
            }
            delivered.forEach { order ->
                val ts = order.createdAt?.toDate()?.time ?: now
                val diff = ((startOfDay(now, 0) - startOfDay(ts, 0)) / 86_400_000L).toInt().coerceAtLeast(0)
                val snap = ((diff / step) * step).coerceAtMost(span - 1)
                val key = keyFmt.format(Date(startOfDay(now, -snap)))
                buckets.getOrPut(key) { mutableListOf() }.add(order)
            }
            buckets.keys.sorted().takeLast(10).map { k ->
                val group = buckets[k].orEmpty()
                val dt = runCatching { keyFmt.parse(k) }.getOrNull()
                VendorChartBucket(
                    label = if (dt != null) lblFmt.format(dt) else k.takeLast(5),
                    gross = group.sumOf { it.subtotal },
                    net = group.sumOf { it.vendorNet },
                    orders = group.size,
                )
            }
        }

        val itemTotals = mutableMapOf<String, TopItemStat>()
        delivered.forEach { order ->
            order.items.forEach { raw ->
                val name = raw["name"] as? String ?: return@forEach
                val qty = (raw["qty"] as? Number)?.toInt() ?: 1
                val unit = (raw["unitPrice"] as? Number)?.toDouble() ?: (raw["price"] as? Number)?.toDouble() ?: 0.0
                val prev = itemTotals[name]
                itemTotals[name] = TopItemStat(name, (prev?.qty ?: 0) + qty, (prev?.revenue ?: 0.0) + unit * qty)
            }
        }

        listOf(scoped.size, delivered.size, active, cancelled.size, gross, commission, net, aov, completion, series, itemTotals.values.sortedByDescending { it.revenue }.take(5))
    }

    @Suppress("UNCHECKED_CAST")
    val totalOrders = computed[0] as Int
    val deliveredCount = computed[1] as Int
    val activeCount = computed[2] as Int
    val cancelledCount = computed[3] as Int
    val grossSales = computed[4] as Double
    val commission = computed[5] as Double
    val netEarnings = computed[6] as Double
    val aov = computed[7] as Double
    val completionPct = computed[8] as Int
    @Suppress("UNCHECKED_CAST")
    val series = computed[9] as List<VendorChartBucket>
    @Suppress("UNCHECKED_CAST")
    val topItems = computed[10] as List<TopItemStat>

    var selectedIdx by remember(series, metricIdx) {
        mutableIntStateOf(series.indexOfLast { bucketValue(it, metricIdx) > 0.0 })
    }
    val maxVal = series.maxOfOrNull { bucketValue(it, metricIdx) }?.coerceAtLeast(1.0) ?: 1.0
    val hasData = series.any { bucketValue(it, metricIdx) > 0.0 }
    val chartAccent = when (metricIdx) {
        1 -> WaselEmerald
        2 -> Color(0xFF1D4ED8)
        else -> MaterialTheme.colorScheme.primary
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isRtl) "تحليلات المبيعات والإيرادات" else "Sales Analytics & Revenue", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = periodDays == 1, onClick = { periodDays = 1 }, label = { Text("اليوم") }, modifier = Modifier.testTag("vendor_period_today"))
                    FilterChip(selected = periodDays == 7, onClick = { periodDays = 7 }, label = { Text("7 أيام") }, modifier = Modifier.testTag("vendor_period_7"))
                    FilterChip(selected = periodDays == 30, onClick = { periodDays = 30 }, label = { Text("30 يوماً") }, modifier = Modifier.testTag("vendor_period_30"))
                    FilterChip(selected = periodDays == 0, onClick = { periodDays = 0 }, label = { Text("الكل") }, modifier = Modifier.testTag("vendor_period_all"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = metricIdx == 0, onClick = { metricIdx = 0 }, label = { Text("المبيعات") })
                    FilterChip(selected = metricIdx == 1, onClick = { metricIdx = 1 }, label = { Text("الصافي") })
                    FilterChip(selected = metricIdx == 2, onClick = { metricIdx = 2 }, label = { Text("الطلبات") })
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().testTag("vendor_revenue_chart"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                text = when (metricIdx) {
                                    1 -> "منحنى صافي الأرباح"
                                    2 -> "منحنى عدد الطلبات"
                                    else -> "منحنى إجمالي المبيعات"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("اضغط على التاريخ لعرض التفاصيل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(chartAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = chartAccent)
                        }
                    }

                    AnimatedVisibility(visible = selectedIdx in series.indices && hasData) {
                        series.getOrNull(selectedIdx)?.let { b ->
                            Surface(color = chartAccent.copy(alpha = 0.10f), shape = RoundedCornerShape(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("تاريخ: ${b.label}", style = MaterialTheme.typography.labelLarge, color = chartAccent)
                                    Text(
                                        when (metricIdx) {
                                            1 -> AccountingEngine.formatMoney(b.net, isRtl)
                                            2 -> "${b.orders} طلب"
                                            else -> AccountingEngine.formatMoney(b.gross, isRtl)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (!hasData) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                                Text("لا توجد مبيعات مسلّمة في هذه الفترة بعد", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Canvas(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                            val h = size.height - 14f
                            for (i in 0..3) {
                                val y = h * (i / 3f)
                                drawLine(
                                    color = Color(0xFFE5E7EB),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                )
                            }
                            val slot = size.width / series.size.coerceAtLeast(1)
                            val bw = (slot * 0.48f).coerceIn(12f, 42f)
                            val pts = mutableListOf<Offset>()
                            series.forEachIndexed { idx, b ->
                                val ratio = (bucketValue(b, metricIdx) / maxVal).toFloat().coerceIn(0f, 1f)
                                val bh = (h - 10f) * ratio
                                val cx = slot * idx + slot / 2f
                                val top = h - bh
                                val sel = idx == selectedIdx
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        if (sel) listOf(chartAccent, chartAccent.copy(alpha = 0.72f))
                                        else listOf(chartAccent.copy(alpha = 0.52f), chartAccent.copy(alpha = 0.2f)),
                                        startY = top,
                                        endY = h,
                                    ),
                                    topLeft = Offset(cx - bw / 2f, top),
                                    size = Size(bw, bh.coerceAtLeast(4f)),
                                    cornerRadius = CornerRadius(10f, 10f),
                                )
                                pts.add(Offset(cx, top))
                            }
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) {
                                        val p = pts[i - 1]
                                        val c = pts[i]
                                        val mx = (p.x + c.x) / 2f
                                        cubicTo(mx, p.y, mx, c.y, c.x, c.y)
                                    }
                                }
                                drawPath(path, color = chartAccent, style = Stroke(4f, cap = StrokeCap.Round))
                            }
                            pts.forEachIndexed { i, o ->
                                drawCircle(Color.White, if (i == selectedIdx) 8f else 5f, o)
                                drawCircle(chartAccent, if (i == selectedIdx) 5.5f else 3.5f, o)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            series.forEachIndexed { idx, b ->
                                Text(
                                    text = b.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == selectedIdx) chartAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { selectedIdx = idx }.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                VendorKpiCard("إجمالي المبيعات", AccountingEngine.formatMoney(grossSales, isRtl), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                VendorKpiCard("صافي الأرباح", AccountingEngine.formatMoney(netEarnings, isRtl), WaselEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                VendorKpiCard("عمولات المنصة", AccountingEngine.formatMoney(commission, isRtl), Color(0xFFB45309), Modifier.weight(1f))
                VendorKpiCard("متوسط الطلب", AccountingEngine.formatMoney(aov, isRtl), Color(0xFF1D4ED8), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                VendorKpiCard("الطلبات المكتملة", "$deliveredCount / $totalOrders", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                VendorKpiCard("معدل الإنجاز", "$completionPct%", WaselEmerald, Modifier.weight(1f))
            }
        }

        item {
            val denom = totalOrders.coerceAtLeast(1).toFloat()
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("توزيع حالات الطلبات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusProgressLine("مكتملة ومسلّمة", deliveredCount, deliveredCount / denom, WaselEmerald)
                    StatusProgressLine("قيد التنفيذ", activeCount, activeCount / denom, MaterialTheme.colorScheme.primary)
                    StatusProgressLine("ملغاة", cancelledCount, cancelledCount / denom, MaterialTheme.colorScheme.error)
                }
            }
        }

        if (topItems.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("المنتجات الأكثر مبيعاً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        topItems.forEachIndexed { idx, stat ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(26.dp).clip(CircleShape).background(WaselAmber.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center,
                                    ) { Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                                    Spacer(Modifier.width(8.dp))
                                    Text("${stat.name} (${stat.qty}×)", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(AccountingEngine.formatMoney(stat.revenue, isRtl), style = MaterialTheme.typography.labelLarge, color = WaselEmerald)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoUploadButton(workerBaseUrl, "تحديث الشعار", { onUpdateImages(storeId, it, null) }, onMessage)
                PhotoUploadButton(workerBaseUrl, "تحديث الغلاف", { onUpdateImages(storeId, null, it) }, onMessage)
            }
        }
    }
}

@Composable
private fun VendorKpiCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun StatusProgressLine(label: String, count: Int, progress: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$count", style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.14f),
        )
    }
}

private fun bucketValue(bucket: VendorChartBucket, metricIdx: Int): Double = when (metricIdx) {
    1 -> bucket.net
    2 -> bucket.orders.toDouble()
    else -> bucket.gross
}

private fun startOfDay(reference: Long, offsetDays: Int): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = reference
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    c.add(Calendar.DAY_OF_YEAR, offsetDays)
    return c.timeInMillis
}
