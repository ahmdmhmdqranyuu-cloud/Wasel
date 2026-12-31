package com.example

import com.example.data.AccountingEngine
import com.example.data.ApprovalStatus
import com.example.data.Coupon
import com.example.data.DeliveryType
import com.example.data.DispatchEngine
import com.example.data.DriverAvailability
import com.example.data.DriverPresence
import com.example.data.OrderStatus
import com.example.data.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketplaceEnginesTest {

    @Test
    fun accounting_platformDeliveryWithCoupon_computesAccurateTotals() {
        val coupon = Coupon(code = "SAVE20", discountPercent = 20.0, maxDiscount = 30.0, minOrder = 100.0, active = true)
        val b = AccountingEngine.calculateOrderTotals(
            subtotal = 200.0,
            coupon = coupon,
            deliveryFee = 25.0,
            commissionPercent = 10.0,
            driverPayout = 18.0,
            deliveryType = DeliveryType.PLATFORM,
        )
        // 20% of 200 = 40, capped at 30
        assertEquals(30.0, b.discount, 0.001)
        // Discounted subtotal = 170; commission = 17; vendorNet = 153
        assertEquals(17.0, b.commissionAmount, 0.001)
        assertEquals(153.0, b.vendorNet, 0.001)
        assertEquals(18.0, b.driverPayout, 0.001)
        assertEquals(195.0, b.total, 0.001)
    }

    @Test
    fun accounting_storeDelivery_zeroDriverPayout() {
        val b = AccountingEngine.calculateOrderTotals(
            subtotal = 100.0,
            coupon = null,
            deliveryFee = 15.0,
            commissionPercent = 12.0,
            driverPayout = 10.0,
            deliveryType = DeliveryType.STORE,
        )
        assertEquals(0.0, b.driverPayout, 0.001)
        assertEquals(12.0, b.commissionAmount, 0.001)
        assertEquals(88.0, b.vendorNet, 0.001)
        assertEquals(115.0, b.total, 0.001)
    }

    @Test
    fun dispatch_ranksNearestApprovedAvailableDriverFirst() {
        val storeLat = 30.0444
        val storeLng = 31.2357
        val candidates = listOf(
            DriverPresence(userId = "far", zoneId = "z1", approvalStatus = ApprovalStatus.APPROVED.name, availabilityStatus = DriverAvailability.AVAILABLE.name, activeOrderCount = 0, lastLat = 30.15, lastLng = 31.35),
            DriverPresence(userId = "near", zoneId = "z1", approvalStatus = ApprovalStatus.APPROVED.name, availabilityStatus = DriverAvailability.AVAILABLE.name, activeOrderCount = 0, lastLat = 30.048, lastLng = 31.238),
            DriverPresence(userId = "unapproved", zoneId = "z1", approvalStatus = ApprovalStatus.PENDING.name, availabilityStatus = DriverAvailability.AVAILABLE.name, activeOrderCount = 0, lastLat = 30.045, lastLng = 31.236),
            DriverPresence(userId = "offline", zoneId = "z1", approvalStatus = ApprovalStatus.APPROVED.name, availabilityStatus = DriverAvailability.OFFLINE.name, activeOrderCount = 0, lastLat = 30.045, lastLng = 31.236),
        )
        val ranked = DispatchEngine.rankDriversForOrder(candidates, storeLat, storeLng, "z1")
        assertEquals(2, ranked.size)
        assertEquals("near", ranked.first().driver.userId)
        assertTrue(ranked.first().distanceKm < ranked.last().distanceKm)
    }

    @Test
    fun orderStatus_terminalLockAndProductDiscount() {
        assertTrue(OrderStatus.DELIVERED.isTerminal())
        assertTrue(OrderStatus.CANCELLED.isTerminal())
        assertTrue(OrderStatus.FAILED.isTerminal())
        assertFalse(OrderStatus.ON_THE_WAY.isTerminal())

        val prod = Product(nameAr = "وجبة", price = 75.0, originalPrice = 100.0)
        assertEquals(25, prod.discountPercent())
    }
}
