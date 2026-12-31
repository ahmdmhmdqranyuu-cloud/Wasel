package com.aistudio.wasel.customer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
                primaryColor = WaselBrandColors.CustomerPrimary,
                primaryContainerColor = WaselBrandColors.CustomerContainer,
            ) {
                CustomerAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerAppRoot(vm: CustomerViewModel = viewModel()) {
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
            appTitle = "واصل — العملاء",
            appSubtitle = "تصفح المتاجر والمطاعم واطلب وتابع مندوبك لحظة بلحظة",
            role = "CUSTOMER",
            icon = Icons.Rounded.ShoppingBag,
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

    val cartCount = state.cart.values.sumOf { it.qty }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (tab) {
                            0 -> "واصل"
                            1 -> "سلة التسوق"
                            2 -> "طلباتي"
                            else -> "حسابي"
                        },
                    )
                },
                actions = {
                    IconButton(
                        onClick = vm::refreshAll,
                        modifier = Modifier.testTag("customer_refresh_button"),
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
                    icon = { Icon(Icons.Rounded.Storefront, contentDescription = "المتاجر") },
                    label = { Text("المتاجر") },
                    modifier = Modifier.testTag("customer_tab_stores"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = {
                        BadgedBox(
                            badge = { if (cartCount > 0) Badge { Text("$cartCount") } },
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = "السلة")
                        }
                    },
                    label = { Text("السلة") },
                    modifier = Modifier.testTag("customer_tab_cart"),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "طلباتي") },
                    label = { Text("طلباتي") },
                    modifier = Modifier.testTag("customer_tab_orders"),
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = "حسابي") },
                    label = { Text("حسابي") },
                    modifier = Modifier.testTag("customer_tab_account"),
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
                    0 -> CustomerHomeTab(
                        state = state,
                        onFilter = vm::filterStores,
                        onOpenStore = vm::openStore,
                        onBackFromStore = vm::closeStore,
                        onAddToCart = vm::addToCart,
                        onChangeCartQty = vm::changeCartQty,
                        onOpenCart = { tab = 1 },
                    )
                    1 -> CustomerCartTab(
                        state = state,
                        onChangeQty = vm::changeCartQty,
                        onPlaceOrder = { addr, phone, coupon, notes, lat, lng ->
                            vm.placeOrder(addr, phone, coupon, notes, lat, lng) { tab = 2 }
                        },
                        onClearCart = vm::clearCart,
                    )
                    2 -> CustomerOrdersTab(
                        orders = state.orders,
                        tracking = state.tracking,
                        onTrackOrder = vm::loadTracking,
                        onCloseTracking = vm::closeTracking,
                        onCancelOrder = vm::cancelOrder,
                        onSubmitReview = vm::submitReview,
                    )
                    else -> CustomerAccountTab(
                        state = state,
                        onRefresh = vm::refreshAll,
                        onLogout = vm::logout,
                    )
                }
            }
        }
    }
}
