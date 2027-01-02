package com.aistudio.wasel.merchant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.ui.components.BackendStatusChip
import com.aistudio.wasel.core.ui.components.BrandNavItem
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
                primaryColor = WaselBrandColors.MerchantPrimary,
                primaryContainerColor = WaselBrandColors.MerchantContainer,
            ) {
                MerchantAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MerchantAppRoot(vm: MerchantViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) } // 0 Home, 1 Products, 2 Orders, 3 Reports, 4 Account
    var openAddTrigger by remember { mutableIntStateOf(0) }
    var pendingInventoryFilter by remember { mutableIntStateOf(0) } // 0 ALL, 1 LOW

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessages()
        }
    }

    if (!state.sessionReady) return

    if (state.user == null) {
        RoleAuthScreen(
            appTitle = "واصل شريك — التجار",
            appSubtitle = "أدر متجرك ومنتجاتك واستقبل الطلبات وتابع صافي أرباحك",
            role = "MERCHANT",
            icon = Icons.Rounded.Storefront,
            isConfigured = state.isConfigured,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = vm::clearMessages,
            onLogin = vm::login,
            onRegister = { name, email, phone, password, _, _, _ ->
                vm.register(name, email, phone, password)
            },
        )
        return
    }

    val pendingOrdersCount = state.orders.count { it.status == "PENDING" }
    val navItems = listOf(
        BrandNavItem("الرئيسية", Icons.Outlined.Home, Icons.Rounded.Home, testTag = "merchant_tab_home"),
        BrandNavItem("المنتجات", Icons.Outlined.Inventory2, Icons.Rounded.Inventory2, testTag = "merchant_tab_store"),
        BrandNavItem("الطلبات", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong, badgeCount = pendingOrdersCount, testTag = "merchant_tab_orders"),
        BrandNavItem("التقارير", Icons.Outlined.Assessment, Icons.Rounded.Assessment, testTag = "merchant_tab_reports"),
        BrandNavItem("حسابي", Icons.Outlined.PersonOutline, Icons.Rounded.Person, testTag = "merchant_tab_account"),
    )

    Scaffold(
        containerColor = WaselBrandColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (tab != 0) {
                WaselGradientHeaderBar(
                    title = when (tab) {
                        1 -> "متجري ومنتجاتي"
                        2 -> "الطلبات الواردة"
                        3 -> "التقارير والأرباح"
                        else -> "حسابي"
                    },
                    icon = when (tab) {
                        1 -> Icons.Rounded.Inventory2
                        2 -> Icons.AutoMirrored.Rounded.ReceiptLong
                        3 -> Icons.Rounded.Assessment
                        else -> Icons.Rounded.Person
                    },
                    applyStatusBarsPadding = true,
                    trailingContent = {
                        BackendStatusChip(state = state.connectionState)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    bottom = padding.calculateBottomPadding(),
                    top = if (tab != 0) padding.calculateTopPadding() else 0.dp,
                )
                .background(WaselBrandColors.Background),
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "merchantTab",
            ) { current ->
                when (current) {
                    0 -> MerchantHomeDashboard(
                        state = state,
                        onRefresh = vm::refreshAll,
                        onSelectStore = vm::selectStore,
                        onOpenOrders = { tab = 2 },
                        onOpenProducts = { tab = 1 },
                        onOpenAddProduct = {
                            openAddTrigger++
                            tab = 1
                        },
                        onOpenLowStock = {
                            pendingInventoryFilter = 1
                            tab = 1
                        },
                        onOpenReports = { tab = 3 },
                        onToggleProductAvailable = { productId, _ ->
                            state.products.firstOrNull { it.id == productId }?.let(vm::toggleProductAvailability)
                        },
                        onDismissError = vm::clearMessages,
                    )
                    1 -> MerchantStoreAndProductsTab(
                        state = state,
                        vm = vm,
                        initialShowAdd = openAddTrigger > 0,
                        initialFilter = if (pendingInventoryFilter == 1) "LOW" else "ALL",
                        onConsumedInitialTrigger = {
                            openAddTrigger = 0
                            pendingInventoryFilter = 0
                        },
                    )
                    2 -> MerchantOrdersTab(
                        orders = state.orders,
                        onAccept = vm::acceptOrder,
                        onReject = vm::rejectOrder,
                        onPrepare = vm::prepareOrder,
                        onReady = vm::markOrderReady,
                    )
                    3 -> MerchantReportsTab(state = state, onLogout = vm::logout)
                    else -> MerchantAccountTab(state = state, onLogout = vm::logout)
                }
            }
        }
    }
}
