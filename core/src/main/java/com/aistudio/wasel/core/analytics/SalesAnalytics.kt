package com.aistudio.wasel.core.analytics

import com.aistudio.wasel.core.model.LedgerEntryDto
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.OrderItemDto
import com.aistudio.wasel.core.network.WaselApiClient
import com.squareup.moshi.Types
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AnalyticsPeriod(val labelAr: String, val days: Int?) {
    TODAY("اليوم", 1),
    WEEK("7 أيام", 7),
    MONTH("30 يوماً", 30),
    ALL("الكل", null),
}

enum class RevenueMetric(val labelAr: String) {
    GROSS("المبيعات"),
    NET("الصافي"),
    ORDERS("الطلبات"),
}

data class DailyRevenuePoint(
    val dayKey: String,
    val label: String,
    val grossSales: Double,
    val netRevenue: Double,
    val commission: Double,
    val orderCount: Int,
)

data class ProductSalesStat(
    val name: String,
    val quantity: Int,
    val revenue: Double,
)

data class StatusBreakdown(
    val delivered: Int,
    val active: Int,
    val cancelled: Int,
) {
    val total: Int get() = delivered + active + cancelled
}

data class SalesAnalyticsSummary(
    val totalOrders: Int,
    val deliveredOrders: Int,
    val grossSales: Double,
    val netRevenue: Double,
    val totalCommission: Double,
    val averageOrderValue: Double,
    val completionRatePercent: Int,
    val dailySeries: List<DailyRevenuePoint>,
    val statusBreakdown: StatusBreakdown,
    val topProducts: List<ProductSalesStat>,
)

object SalesAnalyticsEngine {
    private val orderItemListType = Types.newParameterizedType(List::class.java, OrderItemDto::class.java)
    private val orderItemListAdapter = WaselApiClient.moshi.adapter<List<OrderItemDto>>(orderItemListType)

    fun parseOrderItems(itemsJson: String): List<OrderItemDto> {
        if (itemsJson.isBlank()) return emptyList()
        return runCatching { orderItemListAdapter.fromJson(itemsJson).orEmpty() }.getOrDefault(emptyList())
    }

    fun computeMerchantAnalytics(
        orders: List<OrderDto>,
        period: AnalyticsPeriod,
        nowMillis: Long = System.currentTimeMillis(),
    ): SalesAnalyticsSummary {
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("d/M", Locale.US)

        val cutoff = period.days?.let { days ->
            startOfDayMillis(nowMillis, -(days - 1))
        } ?: Long.MIN_VALUE

        val scoped = orders.filter { it.createdAt == 0L || it.createdAt >= cutoff }
        val delivered = scoped.filter { it.status.equals("DELIVERED", ignoreCase = true) }
        val cancelled = scoped.filter { it.status.equals("CANCELLED", ignoreCase = true) }
        val active = scoped.size - delivered.size - cancelled.size

        val gross = delivered.sumOf { it.subtotal }
        val net = delivered.sumOf { it.vendorNet }
        val commission = delivered.sumOf { it.commissionAmount }
        val aov = if (delivered.isNotEmpty()) gross / delivered.size else 0.0
        val completionRate = if (scoped.isNotEmpty()) ((delivered.size.toDouble() / scoped.size) * 100.0).roundToInt() else 0

        val series = if (period == AnalyticsPeriod.TODAY) {
            val hourSlots = listOf(9 to "9ص", 11 to "11ص", 13 to "1م", 15 to "3م", 17 to "5م", 19 to "7م", 21 to "9م", 23 to "11م")
            val hourBuckets = linkedMapOf<Int, MutableList<OrderDto>>()
            hourSlots.forEach { (h, _) -> hourBuckets[h] = mutableListOf() }
            val cal = Calendar.getInstance()
            delivered.forEach { order ->
                val ts = if (order.createdAt > 0L) order.createdAt else nowMillis
                cal.timeInMillis = ts
                val hr = cal.get(Calendar.HOUR_OF_DAY)
                val slot = hourSlots.minByOrNull { kotlin.math.abs(it.first - hr) }?.first ?: 13
                hourBuckets[slot]?.add(order)
            }
            hourSlots.map { (h, lbl) ->
                val group = hourBuckets[h].orEmpty()
                DailyRevenuePoint(
                    dayKey = "H$h",
                    label = lbl,
                    grossSales = group.sumOf { it.subtotal },
                    netRevenue = group.sumOf { it.vendorNet },
                    commission = group.sumOf { it.commissionAmount },
                    orderCount = group.size,
                )
            }
        } else {
            val dayBuckets = linkedMapOf<String, MutableList<OrderDto>>()
            val bucketCount = when (period) {
                AnalyticsPeriod.WEEK -> 7
                AnalyticsPeriod.MONTH -> 10
                AnalyticsPeriod.ALL -> 7
                AnalyticsPeriod.TODAY -> 8
            }
            val spanDays = period.days ?: 7
            if (period != AnalyticsPeriod.ALL) {
                val step = if (period == AnalyticsPeriod.MONTH) 3 else 1
                for (offset in (spanDays - 1) downTo 0 step step) {
                    val ts = startOfDayMillis(nowMillis, -offset)
                    val key = dayKeyFmt.format(Date(ts))
                    dayBuckets.getOrPut(key) { mutableListOf() }
                }
            }

            delivered.forEach { order ->
                val ts = if (order.createdAt > 0L) order.createdAt else nowMillis
                val key = if (period == AnalyticsPeriod.MONTH) {
                    val diffDays = ((startOfDayMillis(nowMillis, 0) - startOfDayMillis(ts, 0)) / 86_400_000L).toInt().coerceAtLeast(0)
                    val bucketIdx = (diffDays / 3) * 3
                    dayKeyFmt.format(Date(startOfDayMillis(nowMillis, -bucketIdx.coerceAtMost(spanDays - 1))))
                } else {
                    dayKeyFmt.format(Date(ts))
                }
                dayBuckets.getOrPut(key) { mutableListOf() }.add(order)
            }

            val sortedKeys = dayBuckets.keys.sorted().takeLast(bucketCount.coerceAtLeast(1))
            sortedKeys.map { key ->
                val group = dayBuckets[key].orEmpty()
                val parsedDate = runCatching { dayKeyFmt.parse(key) }.getOrNull()
                val label = if (parsedDate != null) labelFmt.format(parsedDate) else key.takeLast(5)
                DailyRevenuePoint(
                    dayKey = key,
                    label = label,
                    grossSales = group.sumOf { it.subtotal },
                    netRevenue = group.sumOf { it.vendorNet },
                    commission = group.sumOf { it.commissionAmount },
                    orderCount = group.size,
                )
            }
        }

        val productTotals = mutableMapOf<String, ProductSalesStat>()
        delivered.forEach { order ->
            parseOrderItems(order.itemsJson).forEach { item ->
                val cleanName = item.name.ifBlank { item.productId }
                val prev = productTotals[cleanName]
                productTotals[cleanName] = ProductSalesStat(
                    name = cleanName,
                    quantity = (prev?.quantity ?: 0) + item.qty,
                    revenue = (prev?.revenue ?: 0.0) + (item.unitPrice * item.qty),
                )
            }
        }

        return SalesAnalyticsSummary(
            totalOrders = scoped.size,
            deliveredOrders = delivered.size,
            grossSales = gross,
            netRevenue = net,
            totalCommission = commission,
            averageOrderValue = aov,
            completionRatePercent = completionRate,
            dailySeries = series,
            statusBreakdown = StatusBreakdown(delivered = delivered.size, active = active, cancelled = cancelled.size),
            topProducts = productTotals.values.sortedByDescending { it.revenue }.take(5),
        )
    }

    fun computeDriverDailyEarnings(
        entries: List<LedgerEntryDto>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<DailyRevenuePoint> {
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("d/M", Locale.US)
        val buckets = linkedMapOf<String, MutableList<LedgerEntryDto>>()
        for (offset in 6 downTo 0) {
            val key = dayKeyFmt.format(Date(startOfDayMillis(nowMillis, -offset)))
            buckets[key] = mutableListOf()
        }
        entries.forEach { entry ->
            val ts = if (entry.createdAt > 0L) entry.createdAt else nowMillis
            val key = dayKeyFmt.format(Date(ts))
            if (buckets.containsKey(key)) {
                buckets[key]?.add(entry)
            }
        }
        return buckets.entries.map { (key, list) ->
            val parsed = runCatching { dayKeyFmt.parse(key) }.getOrNull()
            DailyRevenuePoint(
                dayKey = key,
                label = if (parsed != null) labelFmt.format(parsed) else key.takeLast(5),
                grossSales = list.sumOf { it.totalCollected },
                netRevenue = list.sumOf { it.driverPayout },
                commission = 0.0,
                orderCount = list.size,
            )
        }
    }

    private fun startOfDayMillis(reference: Long, dayOffset: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = reference
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return cal.timeInMillis
    }
}
