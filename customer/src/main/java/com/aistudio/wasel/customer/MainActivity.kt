package com.aistudio.wasel.customer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.ui.components.BackendStatusChip
import com.aistudio.wasel.core.ui.components.BrandNavItem
import com.aistudio.wasel.core.ui.components.RoleAuthScreen
import com.aistudio.wasel.core.ui.components.WaselBrandBottomBar
import com.aistudio.wasel.core.ui.components.WaselGradientHeaderBar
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
    var tab by remember { mutableIntStateOf(0) } // 0 Home, 1 Categories, 2 Orders, 3 Account, 4 Cart

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessages()
        }
    }

    if (!state.sessionReady) return

    if (state.user == null) {
        RoleAuthScreen(
            appTitle = "Wassally • وصلي",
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

    val activeOrdersCount = state.orders.count { it.status !in setOf("DELIVERED", "CANCELLED") }
    val unreadNotifsCount = state.notifications.count { !it.isRead }

    AnimatedContent(
        targetState = state.tracking != null,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically { it / 8 }) togetherWith
                (fadeOut(tween(180)) + slideOutVertically { it / 8 })
        },
        label = "trackingOverlayTransition",
    ) { isTracking ->
        if (isTracking && state.tracking != null) {
            CustomerLiveTrackingScreen(
                tracking = state.tracking!!,
                isFirestoreLive = state.isFirestoreLive,
                lastUpdatedMs = state.lastTrackingUpdatedMs,
                onBack = vm::closeTracking,
                onRefresh = vm::loadTracking,
                onCancelOrder = vm::cancelOrder,
                onSubmitReview = vm::submitReview,
            )
        } else {
            val navItems = listOf(
                BrandNavItem("الرئيسية", Icons.Outlined.Home, Icons.Rounded.Home, testTag = "customer_tab_stores"),
                BrandNavItem("الفئات", Icons.Outlined.GridView, Icons.Rounded.GridView, testTag = "customer_tab_categories"),
                BrandNavItem("طلباتي", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong, badgeCount = activeOrdersCount, testTag = "customer_tab_orders"),
                BrandNavItem("حسابي", Icons.Outlined.PersonOutline, Icons.Rounded.Person, badgeCount = unreadNotifsCount, testTag = "customer_tab_account"),
            )
            val navSlotToTab = listOf(0, 1, 2, 3)
            val selectedNavSlot = navSlotToTab.indexOf(tab).coerceAtLeast(0)

            Scaffold(
                containerColor = WaselBrandColors.Background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (tab == 2 || tab == 3 || tab == 4) {
                        WaselGradientHeaderBar(
                            title = when (tab) {
                                2 -> "طلباتي"
                                3 -> "حسابي"
                                else -> "سلة التسوق"
                            },
                            icon = when (tab) {
                                2 -> Icons.AutoMirrored.Rounded.ReceiptLong
                                3 -> Icons.Rounded.Person
                                else -> Icons.Rounded.ShoppingCart
                            },
                            applyStatusBarsPadding = true,
                            trailingContent = {
                                BackendStatusChip(state = state.connectionState)
                            },
                        )
                    }
                },
                bottomBar = {
                    WaselBrandBottomBar(
                        items = navItems,
                        selectedIndex = selectedNavSlot,
                        onSelect = { slot -> tab = navSlotToTab.getOrElse(slot) { 0 } },
                        centerFabIcon = Icons.Rounded.GridView,
                        centerFabDescription = "الفئات",
                        onCenterFabClick = { tab = 1 },
                    )
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = padding.calculateBottomPadding(),
                            top = if (tab == 2 || tab == 3 || tab == 4) padding.calculateTopPadding() else 0.dp,
                        )
                        .background(WaselBrandColors.Background),
                ) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "customerTab",
                    ) { current ->
                        when (current) {
                            0 -> WassallyCustomerHomeScreen(
                                state = state,
                                onFilter = vm::filterStores,
                                onOpenStore = vm::openStore,
                                onBackFromStore = vm::closeStore,
                                onAddToCart = vm::addToCart,
                                onChangeCartQty = vm::changeCartQty,
                                onOpenCart = { tab = 4 },
                                onOpenCategories = { tab = 1 },
                                onOpenAccount = { tab = 3 },
                                onTrackActiveOrder = vm::loadTracking,
                                onDismissError = vm::clearMessages,
                            )
                            1 -> CustomerCategoriesGridTab(
                                categories = state.categories,
                                selectedCategoryId = state.selectedCategoryId,
                                onSelectCategory = { catId ->
                                    vm.filterStores(catId, state.searchQuery)
                                    tab = 0
                                },
                            )
                            2 -> CustomerOrdersTab(
                                orders = state.orders,
                                tracking = null,
                                onTrackOrder = vm::loadTracking,
                                onCloseTracking = vm::closeTracking,
                                onCancelOrder = vm::cancelOrder,
                                onSubmitReview = vm::submitReview,
                            )
                            3 -> CustomerAccountTab(
                                state = state,
                                onRefresh = vm::refreshAll,
                                onLogout = vm::logout,
                                onMarkNotificationRead = vm::markNotificationRead,
                            )
                            else -> Column(modifier = Modifier.fillMaxSize()) {
                                CustomerCartTab(
                                    state = state,
                                    onChangeQty = vm::changeCartQty,
                                    onPlaceOrder = { addr, phone, coupon, notes, lat, lng ->
                                        vm.placeOrder(addr, phone, coupon, notes, lat, lng) { tab = 2 }
                                    },
                                    onClearCart = vm::clearCart,
                                    onAddToCart = vm::addToCart,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
