package com.aistudio.wasel.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.analytics.AnalyticsPeriod
import com.aistudio.wasel.core.analytics.DailyRevenuePoint
import com.aistudio.wasel.core.analytics.ProductSalesStat
import com.aistudio.wasel.core.analytics.RevenueMetric
import com.aistudio.wasel.core.analytics.SalesAnalyticsSummary
import com.aistudio.wasel.core.analytics.StatusBreakdown
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun RevenueBarChartCard(
    title: String,
    subtitle: String,
    points: List<DailyRevenuePoint>,
    metric: RevenueMetric,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    var selectedIdx by remember(points, metric) {
        val lastNonZero = points.indexOfLast { valueFor(it, metric) > 0.0 }
        mutableIntStateOf(if (lastNonZero >= 0) lastNonZero else -1)
    }

    val maxValue = remember(points, metric) {
        points.maxOfOrNull { valueFor(it, metric) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val hasAnyData = remember(points, metric) { points.any { valueFor(it, metric) > 0.0 } }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("revenue_chart_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = title,
                        tint = accentColor,
                    )
                }
            }

            AnimatedVisibility(visible = selectedIdx in points.indices && hasAnyData) {
                val p = points.getOrNull(selectedIdx)
                if (p != null) {
                    Surface(
                        color = accentColor.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("تاريخ: ${p.label}", style = MaterialTheme.typography.labelLarge, color = accentColor)
                            Text(
                                text = when (metric) {
                                    RevenueMetric.GROSS -> GeoUtils.formatCurrency(p.grossSales)
                                    RevenueMetric.NET -> GeoUtils.formatCurrency(p.netRevenue)
                                    RevenueMetric.ORDERS -> "${p.orderCount} طلب"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (!hasAnyData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "لا توجد بيانات",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            "لا توجد مبيعات مكتملة في هذه الفترة بعد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                ) {
                    val chartHeight = size.height - 16f
                    val gridSteps = 3
                    for (i in 0..gridSteps) {
                        val y = chartHeight * (i.toFloat() / gridSteps)
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                        )
                    }

                    val count = points.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.48f).coerceIn(10f, 44f)

                    val trendPoints = mutableListOf<Offset>()
                    points.forEachIndexed { idx, pt ->
                        val v = valueFor(pt, metric)
                        val ratio = (v / maxValue).toFloat().coerceIn(0f, 1f)
                        val barHeight = (chartHeight - 10f) * ratio
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val topY = chartHeight - barHeight

                        val isSelected = idx == selectedIdx
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isSelected) {
                                    listOf(accentColor, accentColor.copy(alpha = 0.72f))
                                } else {
                                    listOf(accentColor.copy(alpha = 0.55f), accentColor.copy(alpha = 0.22f))
                                },
                                startY = topY,
                                endY = chartHeight,
                            ),
                            topLeft = Offset(centerX - barWidth / 2f, topY),
                            size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                        trendPoints.add(Offset(centerX, topY))
                    }

                    if (trendPoints.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(trendPoints.first().x, trendPoints.first().y)
                            for (i in 1 until trendPoints.size) {
                                val prev = trendPoints[i - 1]
                                val curr = trendPoints[i]
                                val cx = (prev.x + curr.x) / 2f
                                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                        )
                    }

                    trendPoints.forEachIndexed { idx, offset ->
                        drawCircle(color = Color.White, radius = if (idx == selectedIdx) 9f else 6f, center = offset)
                        drawCircle(color = accentColor, radius = if (idx == selectedIdx) 6f else 4f, center = offset)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    points.forEachIndexed { idx, pt ->
                        val isSelected = idx == selectedIdx
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedIdx = idx }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderBreakdownCard(breakdown: StatusBreakdown, modifier: Modifier = Modifier) {
    val total = breakdown.total.coerceAtLeast(1)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("توزيع حالات الطلبات", style = MaterialTheme.typography.titleMedium)
            BreakdownBarRow("مكتملة ومسلّمة", breakdown.delivered, breakdown.delivered.toFloat() / total, WaselBrandColors.Success)
            BreakdownBarRow("قيد التنفيذ", breakdown.active, breakdown.active.toFloat() / total, MaterialTheme.colorScheme.primary)
            BreakdownBarRow("ملغاة", breakdown.cancelled, breakdown.cancelled.toFloat() / total, WaselBrandColors.Danger)
        }
    }
}

@Composable
private fun BreakdownBarRow(label: String, count: Int, progress: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$count", style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.14f),
        )
    }
}

@Composable
fun TopProductsCard(products: List<ProductSalesStat>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("المنتجات الأكثر مبيعاً", style = MaterialTheme.typography.titleMedium)
            if (products.isEmpty()) {
                Text(
                    "تظهر هنا المنتجات الأعلى مبيعاً فور اكتمال الطلبات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                products.forEachIndexed { idx, stat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(stat.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${stat.quantity} قطعة مباعة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(GeoUtils.formatCurrency(stat.revenue), style = MaterialTheme.typography.labelLarge, color = WaselBrandColors.Success)
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodAndMetricControls(
    selectedPeriod: AnalyticsPeriod,
    onPeriodSelected: (AnalyticsPeriod) -> Unit,
    selectedMetric: RevenueMetric,
    onMetricSelected: (RevenueMetric) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnalyticsPeriod.entries.forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { onPeriodSelected(period) },
                    label = { Text(period.labelAr) },
                    modifier = Modifier.testTag("analytics_period_${period.name.lowercase()}"),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RevenueMetric.entries.forEach { metric ->
                FilterChip(
                    selected = selectedMetric == metric,
                    onClick = { onMetricSelected(metric) },
                    label = { Text(metric.labelAr) },
                    modifier = Modifier.testTag("analytics_metric_${metric.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
fun SalesAnalyticsOverviewCards(summary: SalesAnalyticsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("إجمالي المبيعات", GeoUtils.formatCurrency(summary.grossSales), modifier = Modifier.weight(1f))
            MetricCard("صافي الأرباح", GeoUtils.formatCurrency(summary.netRevenue), WaselBrandColors.Success, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("عمولات المنصة", GeoUtils.formatCurrency(summary.totalCommission), WaselBrandColors.Warning, modifier = Modifier.weight(1f))
            MetricCard("متوسط الطلب", GeoUtils.formatCurrency(summary.averageOrderValue), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("الطلبات المكتملة", "${summary.deliveredOrders} / ${summary.totalOrders}", modifier = Modifier.weight(1f))
            MetricCard("معدل الإنجاز", "${summary.completionRatePercent}%", WaselBrandColors.Success, modifier = Modifier.weight(1f))
        }
    }
}

private fun valueFor(point: DailyRevenuePoint, metric: RevenueMetric): Double = when (metric) {
    RevenueMetric.GROSS -> point.grossSales
    RevenueMetric.NET -> point.netRevenue
    RevenueMetric.ORDERS -> point.orderCount.toDouble()
}
