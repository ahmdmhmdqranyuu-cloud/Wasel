package com.aistudio.wasel.driver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.RoleAuthScreen
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.ui.theme.WaselCoreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaselCoreTheme(
                primaryColor = WaselBrandColors.DriverPrimary,
                primaryContainerColor = WaselBrandColors.DriverContainer,
            ) {
                DriverAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DriverAppRoot(vm: DriverViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessages()
        }
    }

    if (!state.sessionReady) return

    if (state.user == null) {
        RoleAuthScreen(
            appTitle = "واصل كابتن — المندوبين",
            appSubtitle = "استقبل طلبات التوصيل وحدّث موقعك الحي وتابع أرباحك",
            role = "DRIVER",
            icon = Icons.Rounded.DeliveryDining,
            isConfigured = state.isConfigured,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = vm::clearMessages,
            onLogin = vm::login,
            onRegister = vm::register,
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (tab) {
                            0 -> "الطلبات المتاحة"
                            1 -> "توصيلاتي النشطة"
                            else -> "الأرباح والسجل"
                        },
                    )
                },
                actions = {
                    IconButton(
                        onClick = vm::refreshAll,
                        modifier = Modifier.testTag("driver_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.LocalShipping, contentDescription = "المتاحة") },
                    label = { Text("المتاحة") },
                    modifier = Modifier.testTag("driver_tab_available"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = "النشطة") },
                    label = { Text("النشطة") },
                    modifier = Modifier.testTag("driver_tab_active"),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "الأرباح") },
                    label = { Text("الأرباح") },
                    modifier = Modifier.testTag("driver_tab_earnings"),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            state.errorMessage?.let { msg ->
                ErrorBanner(
                    message = msg,
                    onDismiss = vm::clearMessages,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> DriverAvailableTab(
                        state = state,
                        onToggleAvailability = vm::toggleAvailability,
                        onClaimOrder = { orderId ->
                            vm.claimOrder(orderId)
                            tab = 1
                        },
                    )
                    1 -> DriverActiveTab(
                        orders = state.assignedOrders,
                        onPushLocation = vm::pushLocation,
                        onPickup = vm::pickupOrder,
                        onOnTheWay = vm::markOnTheWay,
                        onDeliver = vm::deliverOrder,
                    )
                    else -> DriverEarningsTab(state = state, onLogout = vm::logout)
                }
            }
        }
    }
}
