package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.waselDataStore by preferencesDataStore(name = "wasel_prefs")

class PrefsRepository(private val context: Context) {
    private val langKey = stringPreferencesKey("preferred_lang")
    private val fcmTokenKey = stringPreferencesKey("fcm_token")
    private val notifyVendorKey = booleanPreferencesKey("notify_vendor")
    private val notifyDriverKey = booleanPreferencesKey("notify_driver")
    private val notifyCustomerKey = booleanPreferencesKey("notify_customer")

    val preferredLang: Flow<String> = context.waselDataStore.data.map { prefs ->
        prefs[langKey] ?: "ar"
    }

    val fcmToken: Flow<String> = context.waselDataStore.data.map { prefs ->
        prefs[fcmTokenKey].orEmpty()
    }

    val notifyVendor: Flow<Boolean> = context.waselDataStore.data.map { prefs ->
        prefs[notifyVendorKey] ?: true
    }

    val notifyDriver: Flow<Boolean> = context.waselDataStore.data.map { prefs ->
        prefs[notifyDriverKey] ?: true
    }

    val notifyCustomer: Flow<Boolean> = context.waselDataStore.data.map { prefs ->
        prefs[notifyCustomerKey] ?: true
    }

    suspend fun setPreferredLang(lang: String) {
        val safe = if (lang == "en") "en" else "ar"
        context.waselDataStore.edit { it[langKey] = safe }
    }

    suspend fun setFcmToken(token: String) {
        context.waselDataStore.edit { it[fcmTokenKey] = token }
    }

    suspend fun setRoleNotificationEnabled(role: String, enabled: Boolean) {
        context.waselDataStore.edit { prefs ->
            when (role.uppercase()) {
                "VENDOR" -> prefs[notifyVendorKey] = enabled
                "DRIVER" -> prefs[notifyDriverKey] = enabled
                else -> prefs[notifyCustomerKey] = enabled
            }
        }
    }
}
