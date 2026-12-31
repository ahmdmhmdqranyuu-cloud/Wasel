package com.example.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class DispatchCandidate(
    val driver: DriverPresence,
    val distanceKm: Double,
    val score: Double,
)

object DispatchEngine {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if (lat1 == 0.0 && lng1 == 0.0) return -1.0
        if (lat2 == 0.0 && lng2 == 0.0) return -1.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return ((EARTH_RADIUS_KM * c) * 10.0).roundToInt() / 10.0
    }

    fun estimateEtaMinutes(distanceKm: Double, basePrepMinutes: Int = 10): Int {
        if (distanceKm <= 0.0) return max(15, basePrepMinutes + 15)
        // Conservative urban average ~22 km/h => ~2.7 min/km
        val travel = (distanceKm * 2.7).roundToInt()
        return max(10, basePrepMinutes + travel)
    }

    /**
     * Ranks available approved drivers for a store order:
     * - Must be APPROVED and AVAILABLE (or ONLINE with < 3 active orders)
     * - Prefers matching zone, shortest Haversine distance, and fewest active orders.
     */
    fun rankDriversForOrder(
        drivers: List<DriverPresence>,
        storeLat: Double,
        storeLng: Double,
        zoneId: String,
    ): List<DispatchCandidate> {
        return drivers
            .filter {
                it.approvalStatus == ApprovalStatus.APPROVED.name &&
                    (it.availabilityStatus == DriverAvailability.AVAILABLE.name ||
                        it.availabilityStatus == DriverAvailability.ONLINE.name) &&
                    it.activeOrderCount < 3
            }
            .map { driver ->
                val dist = haversineKm(driver.lastLat, driver.lastLng, storeLat, storeLng)
                val effectiveDist = if (dist < 0.0) 15.0 else dist
                val zonePenalty = if (zoneId.isNotBlank() && driver.zoneId == zoneId) 0.0 else 5.0
                val loadPenalty = driver.activeOrderCount * 4.0
                DispatchCandidate(
                    driver = driver,
                    distanceKm = if (dist < 0.0) 0.0 else dist,
                    score = effectiveDist + zonePenalty + loadPenalty,
                )
            }
            .sortedBy { it.score }
    }
}
