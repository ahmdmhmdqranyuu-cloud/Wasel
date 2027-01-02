package com.aistudio.wasel.driver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import com.aistudio.wasel.core.ui.components.BackendStatusChip
import com.aistudio.wasel.core.ui.components.BrandNavItem
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.RoleAuthScreen
import com.aistudio.wasel.core.ui.components.WaselGradientHeaderBar
import com.aistudio.wasel.core.ui.components.WaselPillBottomBar
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.ui.theme.WaselCoreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaselCoreTheme(
                primaryColor = WaselBrandColors.BrandOrange,
                primaryContainerColor = WaselBrandColors.BrandPeach,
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

    val activeCount = state.assignedOrders.count { it.status !in setOf("DELIVERED", "CANCELLED") }
    val navItems = listOf(
        BrandNavItem("الرئيسية", Icons.Outlined.Home, Icons.Rounded.Home, badgeCount = 0, testTag = "driver_tab_home"),
        BrandNavItem("الطلبات", Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong, badgeCount = activeCount, testTag = "driver_tab_active"),
        BrandNavItem("الأرباح", Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet, testTag = "driver_tab_earnings"),
        BrandNavItem("حسابي", Icons.Outlined.Person, Icons.Rounded.Person, testTag = "driver_tab_account"),
    )

    Scaffold(
        containerColor = WaselBrandColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (tab != 0) {
                val title = when (tab) {
                    1 -> "توصيلاتي النشطة"
                    2 -> "الأرباح والسجل"
                    else -> "حسابي"
                }
                val icon = when (tab) {
                    1 -> Icons.AutoMirrored.Rounded.ReceiptLong
                    2 -> Icons.Rounded.AccountBalanceWallet
                    else -> Icons.Rounded.Person
                }
                WaselGradientHeaderBar(
                    title = title,
                    icon = icon,
                    applyStatusBarsPadding = true,
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BackendStatusChip(state = state.connectionState)
                            IconButton(
                                onClick = vm::refreshAll,
                                modifier = Modifier.testTag("driver_refresh_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = Color.White)
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            WaselPillBottomBar(
                items = navItems,
                selectedIndex = tab,
                onSelect = { tab = it },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (tab == 0) 0.dp else padding.calculateTopPadding(),
                    bottom = if (tab == 0) 0.dp else padding.calculateBottomPadding(),
                ),
        ) {
            if (tab != 0 && !state.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = state.errorMessage.orEmpty(),
                    onDismiss = vm::clearMessages,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "driverTabTransition",
                ) { currentTab ->
                    when (currentTab) {
                        0 -> DriverHomeDashboard(
                            state = state,
                            onRefresh = vm::refreshAll,
                            onToggleAvailability = vm::toggleAvailability,
                            onClaimOrder = { orderId ->
                                vm.claimOrder(orderId)
                                tab = 1
                            },
                            onOpenActiveOrders = { tab = 1 },
                            onOpenEarnings = { tab = 2 },
                            onOpenAccount = { tab = 3 },
                            onDismissError = vm::clearMessages,
                        )
                        1 -> DriverActiveTab(
                            orders = state.assignedOrders,
                            arrivedOrderIds = state.arrivedOrderIds,
                            onArrivedAtStore = vm::markArrivedAtStore,
                            onPushLocation = vm::pushLocation,
                            onPickup = vm::pickupOrder,
                            onOnTheWay = vm::markOnTheWay,
                            onDeliver = vm::deliverOrder,
                        )
                        2 -> DriverEarningsTab(
                            state = state,
                            onRequestPayout = vm::requestPayout,
                            onLogout = vm::logout,
                        )
                        else -> DriverAccountTab(state = state, onLogout = vm::logout)
                    }
                }
            }
        }
    }
}
