package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.notifications.NotificationHelper
import com.example.ui.WaselApp

data class NotificationDeepLink(
    val orderId: String = "",
    val role: String = "",
    val nonce: Long = System.currentTimeMillis(),
)

class MainActivity : ComponentActivity() {
    private val deepLinkState = mutableStateOf<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        handleNotificationIntent(intent)
        setContent {
            WaselApp(
                pendingDeepLink = deepLinkState.value,
                onDeepLinkConsumed = { deepLinkState.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val orderId = intent?.getStringExtra(NotificationHelper.EXTRA_ORDER_ID).orEmpty()
        val role = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_ROLE).orEmpty()
        if (orderId.isNotBlank() || role.isNotBlank()) {
            deepLinkState.value = NotificationDeepLink(orderId = orderId, role = role)
        }
    }
}
