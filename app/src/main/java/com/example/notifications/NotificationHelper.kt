package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging

object NotificationHelper {
    private const val TAG = "WaselFCM"

    const val CHANNEL_VENDOR = "wasel_vendor_orders"
    const val CHANNEL_DRIVER = "wasel_driver_dispatch"
    const val CHANNEL_CUSTOMER = "wasel_customer_updates"

    const val TOPIC_VENDORS = "wasel_vendors"
    const val TOPIC_DRIVERS = "wasel_drivers"
    const val TOPIC_CUSTOMERS = "wasel_customers"

    const val EXTRA_ORDER_ID = "extra_order_id"
    const val EXTRA_TARGET_ROLE = "extra_target_role"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return

        val vendorChannel = NotificationChannel(
            CHANNEL_VENDOR,
            "طلبات المتاجر الجديدة",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "تنبيهات فورية للبائعين عند وصول طلب جديد"
            enableVibration(true)
        }

        val driverChannel = NotificationChannel(
            CHANNEL_DRIVER,
            "طلبات التوصيل المتاحة",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "تنبيهات فورية للسائقين بالطلبات الجاهزة للاستلام"
            enableVibration(true)
        }

        val customerChannel = NotificationChannel(
            CHANNEL_CUSTOMER,
            "تحديثات حالة الطلب",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "تنبيهات فورية للعملاء بتحديثات تجهيز وتوصيل الطلب"
            enableVibration(true)
        }

        mgr.createNotificationChannels(listOf(vendorChannel, driverChannel, customerChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun channelForRole(role: String): String = when (role.uppercase()) {
        "VENDOR" -> CHANNEL_VENDOR
        "DRIVER" -> CHANNEL_DRIVER
        else -> CHANNEL_CUSTOMER
    }

    fun topicForRole(role: String): String = when (role.uppercase()) {
        "VENDOR" -> TOPIC_VENDORS
        "DRIVER" -> TOPIC_DRIVERS
        else -> TOPIC_CUSTOMERS
    }

    fun showOrderNotification(
        context: Context,
        title: String,
        body: String,
        role: String = "CUSTOMER",
        orderId: String = "",
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "POST_NOTIFICATIONS permission not granted; skipping system notification")
            return
        }

        val channelId = channelForRole(role)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ORDER_ID, orderId)
            putExtra(EXTRA_TARGET_ROLE, role.uppercase())
        }
        val requestCode = (orderId + role).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val roleTag = when (role.uppercase()) {
            "VENDOR" -> "تنبيه البائع"
            "DRIVER" -> "تنبيه المندوب"
            else -> "تحديث الطلب"
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText(roleTag)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        }.onFailure { err ->
            Log.w(TAG, "Failed to post notification: ${err.message}")
        }
    }

    fun syncTopicSubscription(role: String, subscribe: Boolean) {
        val topic = topicForRole(role)
        runCatching {
            val task = if (subscribe) {
                Firebase.messaging.subscribeToTopic(topic)
            } else {
                Firebase.messaging.unsubscribeFromTopic(topic)
            }
            task.addOnCompleteListener { t ->
                if (!t.isSuccessful) {
                    Log.w(TAG, "FCM topic $topic update failed: ${t.exception?.message}")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "FCM unavailable for topic sync: ${err.message}")
        }
    }

    fun fetchTokenAsync(onResult: (String?) -> Unit) {
        runCatching {
            Firebase.messaging.token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(task.result)
                } else {
                    Log.w(TAG, "Fetching FCM token failed: ${task.exception?.message}")
                    onResult(null)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "FCM unavailable: ${err.message}")
            onResult(null)
        }
    }
}
