package com.example.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

data class OrderFinancialBreakdown(
    val subtotal: Double,
    val discount: Double,
    val deliveryFee: Double,
    val commissionAmount: Double,
    val vendorNet: Double,
    val driverPayout: Double,
    val total: Double,
)

object AccountingEngine {
    private fun roundMoney(value: Double): Double = round(value * 100.0) / 100.0

    fun calculateCouponDiscount(subtotal: Double, coupon: Coupon?): Double {
        if (coupon == null || !coupon.active || subtotal < coupon.minOrder || subtotal <= 0.0) {
            return 0.0
        }
        val raw = subtotal * (coupon.discountPercent.coerceIn(0.0, 100.0) / 100.0)
        val capped = if (coupon.maxDiscount > 0.0) min(raw, coupon.maxDiscount) else raw
        return roundMoney(min(capped, subtotal))
    }

    fun calculateOrderTotals(
        subtotal: Double,
        coupon: Coupon?,
        deliveryFee: Double,
        commissionPercent: Double,
        driverPayout: Double,
        deliveryType: DeliveryType,
    ): OrderFinancialBreakdown {
        val safeSubtotal = roundMoney(max(0.0, subtotal))
        val discount = calculateCouponDiscount(safeSubtotal, coupon)
        val discountedSubtotal = roundMoney(max(0.0, safeSubtotal - discount))
        val safeDeliveryFee = roundMoney(max(0.0, deliveryFee))
        val safeCommissionPct = commissionPercent.coerceIn(0.0, 50.0)
        val commission = roundMoney(discountedSubtotal * (safeCommissionPct / 100.0))
        val vendorNet = roundMoney(max(0.0, discountedSubtotal - commission))
        val actualDriverPayout = if (deliveryType == DeliveryType.PLATFORM) {
            roundMoney(max(0.0, driverPayout))
        } else {
            0.0
        }
        val total = roundMoney(discountedSubtotal + safeDeliveryFee)
        return OrderFinancialBreakdown(
            subtotal = safeSubtotal,
            discount = discount,
            deliveryFee = safeDeliveryFee,
            commissionAmount = commission,
            vendorNet = vendorNet,
            driverPayout = actualDriverPayout,
            total = total,
        )
    }

    fun formatMoney(amount: Double, isRtl: Boolean): String {
        val rounded = roundMoney(amount)
        val text = if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", rounded)
        }
        return if (isRtl) "$text ج.م" else "$text EGP"
    }
}
