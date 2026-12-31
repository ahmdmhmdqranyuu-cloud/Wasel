package com.aistudio.wasel.core

import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.network.WaselApiClient
import com.aistudio.wasel.core.util.GeoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun normalizeBaseUrl_validatesSchemeAndTrailingSlash() {
        assertNull(WaselApiClient.normalizeBaseUrl(""))
        assertNull(WaselApiClient.normalizeBaseUrl("   "))
        assertNull(WaselApiClient.normalizeBaseUrl("ftp://invalid.test"))
        assertEquals(
            "https://wasel.example.workers.dev/",
            WaselApiClient.normalizeBaseUrl("https://wasel.example.workers.dev"),
        )
        assertEquals(
            "https://wasel.example.workers.dev/",
            WaselApiClient.normalizeBaseUrl("https://wasel.example.workers.dev/"),
        )
        assertTrue(WaselApiClient.isConfigured("https://wasel.example.workers.dev"))
        assertFalse(WaselApiClient.isConfigured(""))
    }

    @Test
    fun geoUtils_computesDistanceAndEta() {
        val d = GeoUtils.distanceKm(30.0444, 31.2357, 30.0561, 31.3301)
        assertTrue("Expected ~9km between downtown Cairo and Nasr City, got $d", d in 8.0..11.0)
        val eta = GeoUtils.estimateEtaMinutes(d)
        assertTrue("Expected reasonable ETA, got $eta", eta in 15..30)
        assertEquals(0.0, GeoUtils.distanceKm(0.0, 0.0, 30.0, 31.0), 0.001)
    }

    @Test
    fun moshi_parsesSnakeCaseWorkerResponses() {
        val storeJson = """
            {
              "id": "str_123",
              "owner_id": "usr_1",
              "name_ar": "مطعم النيل",
              "category_id": "restaurants",
              "open_hours": "10:00 - 23:00",
              "open_now": 1,
              "delivery_fee": 25.0,
              "status": "APPROVED",
              "rating_avg": 4.8,
              "rating_count": 12
            }
        """.trimIndent()
        val store = WaselApiClient.moshi.adapter(StoreDto::class.java).fromJson(storeJson)
        assertNotNull(store)
        assertEquals("مطعم النيل", store?.nameAr)
        assertTrue(store?.isOpen == true)
        assertEquals(25.0, store?.deliveryFee ?: 0.0, 0.001)

        val orderJson = """
            {
              "id": "ord_9",
              "store_name": "مطعم النيل",
              "delivery_address": "شارع عباس العقاد",
              "driver_lat": 30.06,
              "driver_lng": 31.34,
              "vendor_net": 158.4,
              "driver_payout": 18.0,
              "payment_status": "COLLECTED",
              "status": "DELIVERED"
            }
        """.trimIndent()
        val order = WaselApiClient.moshi.adapter(OrderDto::class.java).fromJson(orderJson)
        assertNotNull(order)
        assertEquals("DELIVERED", order?.status)
        assertEquals(158.4, order?.vendorNet ?: 0.0, 0.001)
        assertEquals("تم التوصيل", GeoUtils.statusLabelAr(order?.status.orEmpty()))
    }
}
