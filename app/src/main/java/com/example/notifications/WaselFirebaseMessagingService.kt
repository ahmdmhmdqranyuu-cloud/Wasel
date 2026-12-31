package com.example.notifications

import android.util.Log
import com.example.data.PrefsRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service that receives push alerts for:
 * - Vendors (new customer orders)
 * - Drivers (orders waiting for pickup/delivery)
 * - Customers (live order status updates)
 */
class WaselFirebaseMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token updated")
        val prefs = PrefsRepository(applicationContext)
        scope.launch {
            prefs.setFcmToken(token)
            syncTokenToFirestoreIfSignedIn(token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val role = data["role"] ?: "CUSTOMER"
        val orderId = data["orderId"].orEmpty()
        val title = remoteMessage.notification?.title
            ?: data["title"]
            ?: when (role.uppercase()) {
                "VENDOR" -> "طلب جديد وصل!"
                "DRIVER" -> "طلب متاح للتوصيل"
                else -> "تحديث جديد على طلبك"
            }
        val body = remoteMessage.notification?.body
            ?: data["body"]
            ?: if (orderId.isNotBlank()) "تفاصيل الطلب #$orderId" else "افتح تطبيق واصل لمتابعة التفاصيل"

        NotificationHelper.showOrderNotification(
            context = applicationContext,
            title = title,
            body = body,
            role = role,
            orderId = orderId,
        )
    }

    private fun syncTokenToFirestoreIfSignedIn(token: String) {
        runCatching {
            val uid = Firebase.auth.currentUser?.uid ?: return
            val dbId = getString(com.example.R.string.firestore_database_id)
            Firebase.firestore(dbId)
                .collection("users")
                .document(uid)
                .set(mapOf("fcmToken" to token), SetOptions.merge())
        }.onFailure { err ->
            Log.w(TAG, "Skipped Firestore token sync: ${err.message}")
        }
    }

    companion object {
        private const val TAG = "WaselFcmService"
    }
}
