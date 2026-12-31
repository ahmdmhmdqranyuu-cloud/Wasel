package com.aistudio.wasel.core

import com.aistudio.wasel.core.model.AdminOverviewResponse
import com.aistudio.wasel.core.model.AdminUsersResponse
import com.aistudio.wasel.core.model.AppSettingsResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminModelsTest {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    @Test
    fun parsesAppSettingsResponseFromWorkerSnakeCaseJson() {
        val json = """
            {
              "settings": {
                "id": "global",
                "brand_name": "واصل بلس",
                "brand_name_en": "Wasel Plus",
                "primary_hex": "#4338CA",
                "secondary_hex": "#0F8A6E",
                "default_commission_percent": 12.5,
                "default_delivery_fee": 25.0,
                "default_driver_payout": 18.0,
                "cancellation_policy": "قبل القبول",
                "support_phone": "19999",
                "support_whatsapp": "201000000000",
                "updated_at": 1735600000
              }
            }
        """.trimIndent()
        val adapter = moshi.adapter(AppSettingsResponse::class.java)
        val parsed = adapter.fromJson(json)!!
        assertEquals("واصل بلس", parsed.settings.brandName)
        assertEquals("#4338CA", parsed.settings.primaryHex)
        assertEquals(12.5, parsed.settings.defaultCommissionPercent, 0.001)
        assertEquals(25.0, parsed.settings.defaultDeliveryFee, 0.001)
        assertEquals(18.0, parsed.settings.defaultDriverPayout, 0.001)
    }

    @Test
    fun parsesAdminOverviewAndUsersSafely() {
        val ovJson = """
            {
              "users": 12,
              "stores": 3,
              "drivers": 4,
              "pending_stores": 1,
              "pending_drivers": 2,
              "active_orders": 5,
              "financial": { "orders": 20, "gross": 4000.0, "commission": 480.0, "driver_payouts": 300.0 }
            }
        """.trimIndent()
        val ov = moshi.adapter(AdminOverviewResponse::class.java).fromJson(ovJson)!!
        assertEquals(12, ov.users)
        assertEquals(1, ov.pendingStores)
        assertEquals(2, ov.pendingDrivers)
        assertEquals(5, ov.activeOrders)
        assertEquals(480.0, ov.financial.commission, 0.001)

        val usrJson = """
            {
              "users": [
                { "id": "u1", "name": "Sara", "email": "s@x.test", "phone": "010", "role": "CUSTOMER", "suspended": 0, "created_at": 1 },
                { "id": "u2", "name": "Ziad", "email": "z@x.test", "phone": "011", "role": "DRIVER", "suspended": 1, "created_at": 2 }
              ]
            }
        """.trimIndent()
        val users = moshi.adapter(AdminUsersResponse::class.java).fromJson(usrJson)!!.users
        assertFalse(users[0].isSuspended)
        assertTrue(users[1].isSuspended)
    }
}
