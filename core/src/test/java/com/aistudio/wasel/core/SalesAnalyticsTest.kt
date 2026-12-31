package com.aistudio.wasel.core

import com.aistudio.wasel.core.analytics.AnalyticsPeriod
import com.aistudio.wasel.core.analytics.SalesAnalyticsEngine
import com.aistudio.wasel.core.model.LedgerEntryDto
import com.aistudio.wasel.core.model.OrderDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalesAnalyticsTest {

    @Test
    fun computeMerchantAnalytics_calculatesTotalsAovCompletionAndTopProducts() {
        val now = 1_767_225_600_000L // fixed reference timestamp
        val oneDay = 86_400_000L
        val orders = listOf(
            OrderDto(
                id = "o1",
                status = "DELIVERED",
                subtotal = 200.0,
                commissionAmount = 20.0,
                vendorNet = 180.0,
                itemsJson = """[{"productId":"p1","name":"وجبة مشويات","qty":2,"unitPrice":100.0}]""",
                createdAt = now - oneDay,
            ),
            OrderDto(
                id = "o2",
                status = "DELIVERED",
                subtotal = 100.0,
                commissionAmount = 10.0,
                vendorNet = 90.0,
                itemsJson = """[{"productId":"p1","name":"وجبة مشويات","qty":1,"unitPrice":100.0}]""",
                createdAt = now,
            ),
            OrderDto(
                id = "o3",
                status = "PENDING",
                subtotal = 50.0,
                commissionAmount = 5.0,
                vendorNet = 45.0,
                createdAt = now,
            ),
            OrderDto(
                id = "o4",
                status = "CANCELLED",
                subtotal = 80.0,
                createdAt = now,
            ),
        )

        val summary = SalesAnalyticsEngine.computeMerchantAnalytics(orders, AnalyticsPeriod.WEEK, now)
        assertEquals(4, summary.totalOrders)
        assertEquals(2, summary.deliveredOrders)
        assertEquals(300.0, summary.grossSales, 0.001)
        assertEquals(270.0, summary.netRevenue, 0.001)
        assertEquals(30.0, summary.totalCommission, 0.001)
        assertEquals(150.0, summary.averageOrderValue, 0.001)
        assertEquals(50, summary.completionRatePercent)
        assertEquals(7, summary.dailySeries.size)
        assertEquals(2, summary.statusBreakdown.delivered)
        assertEquals(1, summary.statusBreakdown.active)
        assertEquals(1, summary.statusBreakdown.cancelled)
        assertEquals("وجبة مشويات", summary.topProducts.first().name)
        assertEquals(3, summary.topProducts.first().quantity)
        assertEquals(300.0, summary.topProducts.first().revenue, 0.001)
    }

    @Test
    fun computeDriverDailyEarnings_handlesEmptyAndPopulatedLists() {
        val now = 1_767_225_600_000L
        val empty = SalesAnalyticsEngine.computeDriverDailyEarnings(emptyList(), now)
        assertEquals(7, empty.size)
        assertTrue(empty.all { it.netRevenue == 0.0 && it.orderCount == 0 })

        val populated = SalesAnalyticsEngine.computeDriverDailyEarnings(
            listOf(LedgerEntryDto(id = "l1", orderId = "o1", driverPayout = 22.5, totalCollected = 150.0, createdAt = now)),
            now,
        )
        assertEquals(22.5, populated.last().netRevenue, 0.001)
        assertEquals(1, populated.last().orderCount)
    }
}
