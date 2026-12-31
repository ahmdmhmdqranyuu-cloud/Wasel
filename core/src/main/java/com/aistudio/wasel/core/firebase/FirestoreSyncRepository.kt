package com.aistudio.wasel.core.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class SyncedOrderSnapshot(
    val orderId: String = "",
    val status: String = "",
    val driverId: String = "",
    val driverLat: Double = 0.0,
    val driverLng: Double = 0.0,
    val updatedAtMillis: Long = 0L,
)

data class SyncedConfigSnapshot(
    val brandName: String = "واصل",
    val primaryHex: String = "#E1481F",
    val commissionPercent: Double = 10.0,
    val defaultDeliveryFee: Double = 20.0,
    val defaultDriverPayout: Double = 15.0,
    val supportPhone: String = "",
)

/**
 * Shared real-time Firestore synchronization layer across :customer, :merchant, :driver, and :admin.
 * Always targets the named Firestore database ID (`ai-studio-android-92355af6-a6ee-4019-a9af-2f15b64303b6`).
 */
class FirestoreSyncRepository(
    context: Context,
    private val authManager: FirebaseAuthManager = FirebaseAuthManager(context),
) {
    private val appContext = context.applicationContext
    private val databaseId: String = FirebaseSyncConfig.resolveDatabaseId(appContext)

    private fun dbOrNull(): FirebaseFirestore? = FirebaseSyncConfig.firestoreOrNull(appContext, databaseId)

    private fun requireDb(): FirebaseFirestore =
        dbOrNull() ?: throw IllegalStateException("Firestore غير مهيأ — أضف google-services.json لهذا التطبيق.")

    private fun requireUserId(): String =
        authManager.currentUserId()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("سجّل الدخول بحساب Google أولاً لتفعيل المزامنة السحابية.")

    fun isAvailable(): Boolean = FirebaseSyncConfig.isInitialized(appContext)

    fun observeAppConfig(): Flow<SyncedConfigSnapshot?> {
        val db = dbOrNull() ?: return flowOf(null)
        return callbackFlow {
            val reg = db.collection("app_config").document("global")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        logFirestoreError(err, "get", "app_config/global")
                        return@addSnapshotListener
                    }
                    if (snap != null && snap.exists()) {
                        trySend(
                            SyncedConfigSnapshot(
                                brandName = snap.getString("brandName") ?: "واصل",
                                primaryHex = snap.getString("primaryHex") ?: "#E1481F",
                                commissionPercent = snap.getDouble("commissionPercent") ?: 10.0,
                                defaultDeliveryFee = snap.getDouble("defaultDeliveryFee") ?: 20.0,
                                defaultDriverPayout = snap.getDouble("defaultDriverPayout") ?: 15.0,
                                supportPhone = snap.getString("supportPhone") ?: "",
                            ),
                        )
                    } else {
                        trySend(null)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeOrderTracking(orderId: String): Flow<SyncedOrderSnapshot?> {
        val db = dbOrNull() ?: return flowOf(null)
        if (orderId.isBlank()) return flowOf(null)
        return callbackFlow {
            val path = "orders/$orderId"
            val reg = db.document(path).addSnapshotListener { snap, err ->
                if (err != null) {
                    logFirestoreError(err, "get", path)
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val ts = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    trySend(
                        SyncedOrderSnapshot(
                            orderId = snap.id,
                            status = snap.getString("status").orEmpty(),
                            driverId = snap.getString("driverId").orEmpty(),
                            driverLat = snap.getDouble("driverLat") ?: 0.0,
                            driverLng = snap.getDouble("driverLng") ?: 0.0,
                            updatedAtMillis = ts?.toDate()?.time ?: 0L,
                        ),
                    )
                } else {
                    trySend(null)
                }
            }
            awaitClose { reg.remove() }
        }
    }

    suspend fun syncUserProfile(
        name: String,
        email: String,
        phone: String,
        role: String,
    ): Result<Unit> = runFirestoreWrite("write", "users") {
        val uid = requireUserId()
        val mappedRole = if (role.equals("MERCHANT", ignoreCase = true)) "VENDOR" else role.uppercase()
        val data = hashMapOf<String, Any>(
            "userId" to uid,
            "name" to name.trim(),
            "email" to email.trim().lowercase(),
            "phone" to phone.trim(),
            "role" to mappedRole,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        requireDb().collection("users").document(uid).set(data, SetOptions.merge()).await()
    }

    suspend fun syncDriverPresence(
        lat: Double,
        lng: Double,
        availability: String,
    ): Result<Unit> = runFirestoreWrite("write", "driver_presence") {
        val uid = requireUserId()
        val payload = hashMapOf<String, Any>(
            "driverId" to uid,
            "lat" to lat,
            "lng" to lng,
            "availabilityStatus" to availability.uppercase(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        requireDb().collection("driver_presence").document(uid).set(payload, SetOptions.merge()).await()
    }

    suspend fun syncOrderDriverLocation(
        orderId: String,
        lat: Double,
        lng: Double,
    ): Result<Unit> = runFirestoreWrite("update", "orders/$orderId") {
        requireUserId()
        requireDb().collection("orders").document(orderId).update(
            mapOf(
                "driverLat" to lat,
                "driverLng" to lng,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun syncAppConfig(
        brandName: String,
        brandNameEn: String,
        primaryHex: String,
        secondaryHex: String,
        commissionPercent: Double,
        defaultDeliveryFee: Double,
        defaultDriverPayout: Double,
        cancellationPolicy: String,
        supportPhone: String,
        supportWhatsapp: String,
    ): Result<Unit> = runFirestoreWrite("write", "app_config/global") {
        requireUserId()
        val data = hashMapOf<String, Any>(
            "brandName" to brandName.trim(),
            "brandNameEn" to brandNameEn.trim(),
            "primaryHex" to primaryHex.trim(),
            "secondaryHex" to secondaryHex.trim(),
            "commissionPercent" to commissionPercent,
            "defaultDeliveryFee" to defaultDeliveryFee,
            "defaultDriverPayout" to defaultDriverPayout,
            "cancellationPolicy" to cancellationPolicy.trim(),
            "supportPhone" to supportPhone.trim(),
            "supportWhatsapp" to supportWhatsapp.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        requireDb().collection("app_config").document("global").set(data, SetOptions.merge()).await()
    }

    private suspend fun runFirestoreWrite(
        operation: String,
        path: String,
        block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, operation, path)
        Result.failure(e)
    }

    private fun logFirestoreError(exception: Throwable, operationType: String, path: String) {
        val causes = generateSequence(exception) { it.cause }
        val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception
        val user = authManager.currentUser()
        val providers = user?.providerData?.map {
            JSONObject().apply {
                put("providerId", it.providerId)
                put("email", it.email)
            }
        } ?: emptyList()
        val payload = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType)
            put("path", path)
            put("databaseId", databaseId)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", user?.uid)
                    put("email", user?.email)
                    put("emailVerified", user?.isEmailVerified)
                    put("providerInfo", JSONArray(providers))
                },
            )
        }
        Log.e("WaselFirestoreSync", "Firestore Error: $payload")
    }
}
