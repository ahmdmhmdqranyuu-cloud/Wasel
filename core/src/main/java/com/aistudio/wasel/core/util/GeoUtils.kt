package com.aistudio.wasel.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if (!hasValidCoord(lat1, lng1) || !hasValidCoord(lat2, lng2)) return 0.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun hasValidCoord(lat: Double, lng: Double): Boolean {
        return lat != 0.0 && lng != 0.0 && lat in -90.0..90.0 && lng in -180.0..180.0
    }

    fun estimateEtaMinutes(distanceKm: Double, avgSpeedKmh: Double = 28.0): Int {
        if (distanceKm <= 0.1) return 2
        return ((distanceKm / avgSpeedKmh) * 60.0).roundToInt().coerceIn(2, 120)
    }

    fun formatCurrency(amount: Double, symbol: String = "ج.م"): String {
        return String.format(Locale.US, "%.2f %s", amount, symbol)
    }

    fun openExternalNavigation(context: Context, lat: Double, lng: Double, label: String) {
        val uri = if (hasValidCoord(lat, lng)) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(label)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    fun openDialer(context: Context, phone: String) {
        val cleaned = phone.trim().filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    fun statusLabelAr(status: String): String = when (status.uppercase(Locale.US)) {
        "PENDING" -> "بانتظار قبول المتجر"
        "ACCEPTED" -> "تم القبول"
        "PREPARING" -> "جاري التجهيز"
        "READY" -> "جاهز للتسليم"
        "WAITING_FOR_DRIVER" -> "بانتظار مندوب"
        "DRIVER_ASSIGNED" -> "تم تعيين مندوب"
        "ARRIVED_AT_STORE" -> "وصل المندوب للمتجر"
        "PICKED_UP" -> "تم الاستلام من المتجر"
        "ON_THE_WAY" -> "في الطريق إليك"
        "APPROACHING_CUSTOMER" -> "اقترب المندوب منك"
        "DELIVERED" -> "تم التوصيل"
        "CANCELLED" -> "ملغي"
        else -> status
    }

    fun payoutStatusLabelAr(status: String): String = when (status.uppercase(Locale.US)) {
        "PENDING" -> "قيد المراجعة"
        "APPROVED" -> "معتمد"
        "PAID" -> "تم التحويل"
        "REJECTED" -> "مرفوض"
        else -> status
    }

    fun approvalLabelAr(status: String): String = when (status.uppercase(Locale.US)) {
        "APPROVED" -> "معتمد"
        "SUSPENDED" -> "موقوف"
        else -> "قيد المراجعة"
    }
}

