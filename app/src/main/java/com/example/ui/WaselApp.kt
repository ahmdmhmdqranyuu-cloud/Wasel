package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.NotificationDeepLink
import com.example.data.OrderStatus
import com.example.data.PrefsRepository
import com.example.data.ReviewTarget
import com.example.notifications.NotificationHelper
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.ActiveAppSwitcherBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AppSuiteHubScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.DriverDashboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrderTrackingMapScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StoreDetailScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.VendorDashboardScreen
import com.example.ui.screens.WaselAppMode
import com.example.ui.strings.ArabicStrings
import com.example.ui.strings.EnglishStrings
import com.example.ui.strings.LocalAppStrings
import com.aistudio.wasel.core.ui.components.BrandNavItem
import com.aistudio.wasel.core.ui.components.WaselBrandBottomBar
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.ui.theme.WaselEmerald
import com.example.ui.theme.WaselTheme
import com.example.ui.viewmodel.LocalMarketplaceViewModel
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding

private enum class CustomerSubScreen {
    NONE, STORE, PRODUCT, CART, NOTIFICATIONS, SUPPORT, TRACK_ORDER
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val tag: String,
)

@Composable
fun WaselApp(
    pendingDeepLink: NotificationDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val vm: LocalMarketplaceViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                LocalMarketplaceViewModel(
                    prefs = PrefsRepository(app),
                    appContext = app.applicationContext,
                )
            }
        }
    )

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.refreshFcmRegistration()
    }

    val lang by vm.preferredLang.collectAsStateWithLifecycle()
    val fcmToken by vm.fcmToken.collectAsStateWithLifecycle()
    val notifyVendor by vm.notifyVendor.collectAsStateWithLifecycle()
    val notifyDriver by vm.notifyDriver.collectAsStateWithLifecycle()
    val notifyCustomer by vm.notifyCustomer.collectAsStateWithLifecycle()

    val config by vm.appConfig.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val banners by vm.banners.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val zones by vm.zones.collectAsStateWithLifecycle()
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val stores by vm.allStores.collectAsStateWithLifecycle()
    val products by vm.allProducts.collectAsStateWithLifecycle()
    val allOrders by vm.allOrders.collectAsStateWithLifecycle()
    val driverProfile by vm.driverProfile.collectAsStateWithLifecycle()
    val driverPresence by vm.driverPresence.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val tickets by vm.tickets.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val appliedCoupon by vm.appliedCoupon.collectAsStateWithLifecycle()
    val selectedAddress by vm.selectedAddress.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    val strings = if (lang == "en") EnglishStrings else ArabicStrings
    val brandLabel = if (strings.isRtl) config.brandName else config.brandNameEn.ifBlank { config.brandName }

    var appMode by remember { mutableStateOf(WaselAppMode.HUB) }
    var customerTab by remember { mutableIntStateOf(0) }
    var customerSub by remember { mutableStateOf(CustomerSubScreen.NONE) }
    var selectedStoreId by remember { mutableStateOf<String?>(null) }
    var selectedProductId by remember { mutableStateOf<String?>(null) }
    var trackingOrderId by remember { mutableStateOf<String?>(null) }
    var driverTrackingOrderId by remember { mutableStateOf<String?>(null) }
    var adminTrackingOrderId by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }

    // Route FCM notification deep links straight into the matching app!
    LaunchedEffect(pendingDeepLink?.nonce) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        when (link.role.uppercase()) {
            "VENDOR" -> {
                appMode = WaselAppMode.VENDOR
            }
            "DRIVER" -> {
                driverTrackingOrderId = null
                appMode = WaselAppMode.DRIVER
            }
            else -> {
                appMode = WaselAppMode.CUSTOMER
                if (link.orderId.isNotBlank()) {
                    trackingOrderId = link.orderId
                    customerSub = CustomerSubScreen.TRACK_ORDER
                } else {
                    customerSub = CustomerSubScreen.NONE
                    customerTab = 3
                }
            }
        }
        onDeepLinkConsumed()
    }

    val availableProducts = remember(products) { products.filter { it.available } }
    val pendingVendorOrdersCount = remember(allOrders) {
        allOrders.count { it.parsedStatus() in listOf(OrderStatus.PENDING, OrderStatus.ACCEPTED, OrderStatus.PREPARING) }
    }
    val availableDriverOrders = remember(allOrders) {
        allOrders.filter { it.parsedStatus() == OrderStatus.WAITING_FOR_DRIVER && it.driverId.isBlank() }
    }
    val assignedDriverOrders = remember(allOrders) {
        allOrders.filter { it.driverId == vm.currentUserId }
    }
    val activeCustomerOrdersCount = remember(allOrders) {
        allOrders.count { !it.parsedStatus().isTerminal() }
    }
    val deliveredOrdersCount = remember(allOrders) {
        allOrders.count { it.parsedStatus() == OrderStatus.DELIVERED }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        val m = message
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            vm.clearMessage()
        }
    }

    // Unified orange brand identity across Customer / Vendor / Driver matching the reference design
    val modePrimaryHex = when (appMode) {
        WaselAppMode.ADMIN -> "#4338CA"
        else -> "#F25C05"
    }
    val modeSecondaryHex = "#0F9D8A"

    val customerTabs = listOf(
        NavTab(strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, tag = "nav_home"),
        NavTab(strings.navCategories, Icons.Rounded.GridView, Icons.Outlined.GridView, tag = "nav_categories"),
        NavTab(strings.navSearch, Icons.Rounded.Search, Icons.Outlined.Search, tag = "nav_search"),
        NavTab(strings.navOrders, Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, badgeCount = activeCustomerOrdersCount, tag = "nav_orders"),
        NavTab(strings.navAccount, Icons.Rounded.Person, Icons.Outlined.Person, tag = "nav_account"),
    )
    val customerBottomItems = listOf(
        BrandNavItem(strings.navHome, Icons.Outlined.Home, Icons.Rounded.Home, testTag = "nav_home"),
        BrandNavItem(strings.navCategories, Icons.Outlined.GridView, Icons.Rounded.GridView, testTag = "nav_categories"),
        BrandNavItem(strings.navOrders, Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong, badgeCount = activeCustomerOrdersCount, testTag = "nav_orders"),
        BrandNavItem(strings.navAccount, Icons.Outlined.Person, Icons.Rounded.Person, testTag = "nav_account"),
    )
    // Preserve existing customerTab indices: 0 Home, 1 Categories, 2 Search, 3 Orders, 4 Account
    val navSlotToTab = listOf(0, 1, 3, 4)
    val selectedNavSlot = navSlotToTab.indexOf(customerTab).let { if (it >= 0) it else 0 }

    val hasGradientTopHeader = (appMode == WaselAppMode.CUSTOMER && customerSub == CustomerSubScreen.NONE) ||
        appMode == WaselAppMode.VENDOR ||
        (appMode == WaselAppMode.DRIVER && driverTrackingOrderId == null)

    CompositionLocalProvider(LocalAppStrings provides strings) {
        WaselTheme(
            primaryHex = modePrimaryHex,
            secondaryHex = modeSecondaryHex,
            isRtl = strings.isRtl,
            darkTheme = false,
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) },
                bottomBar = {
                    if (appMode == WaselAppMode.CUSTOMER && customerSub == CustomerSubScreen.NONE) {
                        WaselBrandBottomBar(
                            items = customerBottomItems,
                            selectedIndex = selectedNavSlot,
                            onSelect = { slot -> customerTab = navSlotToTab.getOrElse(slot) { 0 } },
                            centerFabIcon = Icons.Rounded.GridView,
                            centerFabDescription = strings.navCategories,
                            onCenterFabClick = { customerTab = 1 },
                        )
                    }
                },
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = padding.calculateBottomPadding())
                        .then(if (hasGradientTopHeader) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
                        .imePadding(),
                ) {
                    when (appMode) {
                        // ===== 0. 3-APP LAUNCHER HUB =====
                        WaselAppMode.HUB -> AppSuiteHubScreen(
                            brandName = brandLabel,
                            storesCount = stores.size,
                            activeCustomerOrders = activeCustomerOrdersCount,
                            pendingVendorOrders = pendingVendorOrdersCount,
                            availableDriverOrders = availableDriverOrders.size,
                            deliveredOrders = deliveredOrdersCount,
                            onSelectMode = { mode ->
                                appMode = mode
                                customerSub = CustomerSubScreen.NONE
                                driverTrackingOrderId = null
                                adminTrackingOrderId = null
                            },
                            onToggleLang = vm::toggleLanguage,
                        )

                        // ===== 1. CUSTOMER APP (تطبيق العميل) =====
                        WaselAppMode.CUSTOMER -> {
                            BackHandler(enabled = customerSub == CustomerSubScreen.NONE) {
                                appMode = WaselAppMode.HUB
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (customerSub == CustomerSubScreen.NONE && customerTab != 0) {
                                    ActiveAppSwitcherBar(
                                        appName = if (strings.isRtl) "$brandLabel - تطبيق العميل" else "$brandLabel - Customer App",
                                        accentColor = WaselBrandColors.BrandOrange,
                                        icon = Icons.Rounded.ShoppingBag,
                                        onSwitchApp = { appMode = WaselAppMode.HUB },
                                    )
                                }
                                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    val useRail = maxWidth >= 600.dp && customerSub == CustomerSubScreen.NONE
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        if (useRail) {
                                            NavigationRail {
                                                customerTabs.forEachIndexed { idx, tab ->
                                                    NavigationRailItem(
                                                        selected = customerTab == idx,
                                                        onClick = { customerTab = idx },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (customerTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label,
                                                            )
                                                        },
                                                        label = { Text(tab.label) },
                                                    )
                                                }
                                            }
                                        }
                                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                            when (customerSub) {
                                                CustomerSubScreen.TRACK_ORDER -> {
                                                    val order = allOrders.firstOrNull { it.id == trackingOrderId }
                                                    if (order != null) {
                                                        OrderTrackingMapScreen(
                                                            order = order,
                                                            driver = driverProfile,
                                                            onBack = { customerSub = CustomerSubScreen.NONE },
                                                            onAdvanceLivePreview = { id -> vm.advanceDriverLocationPreview(id) },
                                                            onMarkDelivered = { ord -> vm.updateOrderStatus(ord, OrderStatus.DELIVERED, "", true) },
                                                        )
                                                    } else {
                                                        customerSub = CustomerSubScreen.NONE
                                                    }
                                                }
                                                CustomerSubScreen.STORE -> {
                                                    val store = stores.firstOrNull { it.id == selectedStoreId }
                                                    if (store != null) {
                                                        StoreDetailScreen(
                                                            store = store,
                                                            products = availableProducts,
                                                            isFavorite = store.id in profile.favoriteStoreIds,
                                                            onBack = { customerSub = CustomerSubScreen.NONE },
                                                            onToggleFavorite = { vm.toggleFavoriteStore(store.id) },
                                                            onSelectProduct = { prod ->
                                                                selectedProductId = prod.id
                                                                customerSub = CustomerSubScreen.PRODUCT
                                                            },
                                                        )
                                                    } else {
                                                        customerSub = CustomerSubScreen.NONE
                                                    }
                                                }
                                                CustomerSubScreen.PRODUCT -> {
                                                    val product = products.firstOrNull { it.id == selectedProductId }
                                                    val store = stores.firstOrNull { it.id == (selectedStoreId ?: product?.storeId) }
                                                    if (product != null && store != null) {
                                                        ProductDetailScreen(
                                                            product = product,
                                                            store = store,
                                                            isFavorite = product.id in profile.favoriteProductIds,
                                                            onBack = { customerSub = CustomerSubScreen.STORE },
                                                            onToggleFavorite = { vm.toggleFavoriteProduct(product.id) },
                                                            onAddToCart = { q, opt, addons, note ->
                                                                vm.addToCart(product, store, q, opt, addons, note)
                                                            },
                                                        )
                                                    } else {
                                                        customerSub = CustomerSubScreen.NONE
                                                    }
                                                }
                                                CustomerSubScreen.CART -> CartScreen(
                                                    cart = cart,
                                                    coupon = appliedCoupon,
                                                    config = config,
                                                    zones = zones,
                                                    selectedAddress = selectedAddress ?: profile.parsedAddresses().firstOrNull(),
                                                    defaultPhone = profile.phone,
                                                    isBusy = false,
                                                    onBack = { customerSub = CustomerSubScreen.NONE },
                                                    onUpdateQty = vm::updateCartQty,
                                                    onApplyCoupon = vm::applyCouponCode,
                                                    onPlaceOrder = { notes, phone, addr, lat, lng ->
                                                        vm.placeCurrentOrder(notes, phone, addr, lat, lng) {
                                                            customerSub = CustomerSubScreen.NONE
                                                            customerTab = 3
                                                        }
                                                    },
                                                    storeProducts = availableProducts.filter { it.storeId == cart.firstOrNull()?.store?.id },
                                                    onAddSuggested = { prod, st -> vm.addToCart(prod, st) },
                                                )
                                                CustomerSubScreen.NOTIFICATIONS -> NotificationsScreen(
                                                    notifications = notifications,
                                                    onBack = { customerSub = CustomerSubScreen.NONE },
                                                    onMarkRead = vm::markNotificationRead,
                                                )
                                                CustomerSubScreen.SUPPORT -> SupportScreen(
                                                    tickets = tickets,
                                                    onBack = { customerSub = CustomerSubScreen.NONE },
                                                    onCreateTicket = vm::createTicket,
                                                )
                                                CustomerSubScreen.NONE -> when (customerTab) {
                                                    0 -> CustomerHomeScreen(
                                                        brandName = brandLabel,
                                                        selectedAddress = selectedAddress ?: profile.parsedAddresses().firstOrNull(),
                                                        categories = categories,
                                                        banners = banners,
                                                        stores = stores,
                                                        products = availableProducts,
                                                        favoriteStoreIds = profile.favoriteStoreIds,
                                                        cartCount = cart.sumOf { it.qty },
                                                        cartTotal = cart.sumOf { it.product.price * it.qty },
                                                        unreadNotifs = notifications.count { !it.read },
                                                        onOpenSearch = { customerTab = 2 },
                                                        onOpenCart = { customerSub = CustomerSubScreen.CART },
                                                        onOpenNotifications = {
                                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                            }
                                                            customerSub = CustomerSubScreen.NOTIFICATIONS
                                                        },
                                                        onOpenCategories = { customerTab = 1 },
                                                        onSelectCategory = { cat ->
                                                            categoryFilter = cat
                                                            customerTab = 2
                                                        },
                                                        onSelectStore = { st ->
                                                            selectedStoreId = st.id
                                                            customerSub = CustomerSubScreen.STORE
                                                        },
                                                        onSelectProduct = { prod, st ->
                                                            selectedStoreId = st.id
                                                            selectedProductId = prod.id
                                                            customerSub = CustomerSubScreen.PRODUCT
                                                        },
                                                        onQuickAddToCart = { prod, st -> vm.addToCart(prod, st) },
                                                        onOpenAccount = { customerTab = 4 },
                                                        onToggleFavoriteStore = vm::toggleFavoriteStore,
                                                    )
                                                    1 -> CategoriesScreen(
                                                        categories = categories,
                                                        onSelectCategory = { cat ->
                                                            categoryFilter = cat
                                                            customerTab = 2
                                                        },
                                                    )
                                                    2 -> SearchScreen(
                                                        initialCategoryFilter = categoryFilter,
                                                        stores = stores,
                                                        products = availableProducts,
                                                        favoriteStoreIds = profile.favoriteStoreIds,
                                                        onClearCategoryFilter = { categoryFilter = null },
                                                        onSelectStore = { st ->
                                                            selectedStoreId = st.id
                                                            customerSub = CustomerSubScreen.STORE
                                                        },
                                                        onSelectProduct = { prod, st ->
                                                            selectedStoreId = st.id
                                                            selectedProductId = prod.id
                                                            customerSub = CustomerSubScreen.PRODUCT
                                                        },
                                                        onToggleFavoriteStore = vm::toggleFavoriteStore,
                                                    )
                                                    3 -> OrdersScreen(
                                                        orders = allOrders,
                                                        onCancelOrder = { ord -> vm.updateOrderStatus(ord, OrderStatus.CANCELLED, "ألغى العميل الطلب") },
                                                        onReorder = { ord ->
                                                            vm.reorderFromOrder(ord)
                                                            customerSub = CustomerSubScreen.CART
                                                        },
                                                        onRateOrder = { ord, stR, drR, comment ->
                                                            vm.submitReview(ord.id, ReviewTarget.STORE, ord.storeId, stR, comment)
                                                            if (ord.driverId.isNotBlank()) {
                                                                vm.submitReview(ord.id, ReviewTarget.DRIVER, ord.driverId, drR, comment)
                                                            }
                                                        },
                                                        onTrackOrder = { ord ->
                                                            trackingOrderId = ord.id
                                                            customerSub = CustomerSubScreen.TRACK_ORDER
                                                        },
                                                    )
                                                    else -> AccountScreen(
                                                        profile = profile,
                                                        userEmail = vm.userEmail,
                                                        isAdmin = vm.isAdmin,
                                                        favoriteStores = stores.filter { it.id in profile.favoriteStoreIds },
                                                        zones = zones,
                                                        unreadNotifs = notifications.count { !it.read },
                                                        onToggleLang = vm::toggleLanguage,
                                                        onOpenVendor = { appMode = WaselAppMode.VENDOR },
                                                        onOpenDriver = { appMode = WaselAppMode.DRIVER },
                                                        onOpenAdmin = { appMode = WaselAppMode.ADMIN },
                                                        onOpenNotifications = { customerSub = CustomerSubScreen.NOTIFICATIONS },
                                                        onOpenSupport = { customerSub = CustomerSubScreen.SUPPORT },
                                                        onUpdateProfile = vm::updateProfile,
                                                        onSaveAddress = vm::saveAddress,
                                                        onSelectAddress = {
                                                            vm.selectAddress(it)
                                                            vm.showMessage(if (strings.isRtl) "تم اختيار العنوان" else "Address selected")
                                                        },
                                                        onSignOut = null,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ===== 2. VENDOR APP (تطبيق البائع المستقل) =====
                        WaselAppMode.VENDOR -> {
                            BackHandler { appMode = WaselAppMode.HUB }
                            Column(modifier = Modifier.fillMaxSize()) {
                                ActiveAppSwitcherBar(
                                    appName = if (strings.isRtl) "$brandLabel - تطبيق التاجر" else "$brandLabel - Merchant App",
                                    accentColor = WaselBrandColors.BrandOrange,
                                    icon = Icons.Rounded.Storefront,
                                    onSwitchApp = { appMode = WaselAppMode.HUB },
                                )
                                VendorDashboardScreen(
                                    stores = stores,
                                    products = products,
                                    orders = allOrders,
                                    ledger = ledger,
                                    categories = categories,
                                    zones = zones,
                                    workerBaseUrl = config.workerBaseUrl,
                                    onBack = { appMode = WaselAppMode.HUB },
                                    onRegisterStore = vm::registerStore,
                                    onToggleOpen = vm::toggleStoreOpen,
                                    onUpdateStoreDetails = vm::updateStoreDetails,
                                    onUpdateImages = vm::updateStoreLogoOrCover,
                                    onSaveProduct = vm::saveProduct,
                                    onToggleProductAvailable = vm::toggleProductAvailability,
                                    onAdjustProductStock = vm::adjustProductStock,
                                    onDuplicateProduct = vm::duplicateProduct,
                                    onDeleteProduct = vm::deleteProduct,
                                    onUpdateOrderStatus = vm::updateOrderStatus,
                                    onMessage = vm::showMessage,
                                    showBackButton = false,
                                )
                            }
                        }

                        // ===== 3. DRIVER APP (تطبيق الدليفري المستقل) =====
                        WaselAppMode.DRIVER -> {
                            val trackingOrder = driverTrackingOrderId?.let { id -> allOrders.firstOrNull { it.id == id } }
                            if (trackingOrder != null) {
                                OrderTrackingMapScreen(
                                    order = trackingOrder,
                                    driver = driverProfile,
                                    onBack = { driverTrackingOrderId = null },
                                    onAdvanceLivePreview = { id -> vm.advanceDriverLocationPreview(id) },
                                    onMarkDelivered = { ord -> vm.updateOrderStatus(ord, OrderStatus.DELIVERED, "", true) },
                                )
                            } else {
                                BackHandler { appMode = WaselAppMode.HUB }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    ActiveAppSwitcherBar(
                                        appName = if (strings.isRtl) "$brandLabel - تطبيق المندوب" else "$brandLabel - Driver App",
                                        accentColor = WaselBrandColors.BrandOrange,
                                        icon = Icons.Rounded.DeliveryDining,
                                        onSwitchApp = { appMode = WaselAppMode.HUB },
                                    )
                                    DriverDashboardScreen(
                                        driver = driverProfile,
                                        availableOrders = availableDriverOrders,
                                        assignedOrders = assignedDriverOrders,
                                        zones = zones,
                                        workerBaseUrl = config.workerBaseUrl,
                                        onBack = { appMode = WaselAppMode.HUB },
                                        onRegisterDriver = { _, _, _, _, _, _, _, _ -> },
                                        onSetAvailability = vm::setDriverAvailability,
                                        onClaimOrder = vm::claimOrder,
                                        onDeclineOrder = vm::declineOrder,
                                        onProgressOrder = { ord, st, paid -> vm.updateOrderStatus(ord, st, "", paid) },
                                        onMessage = vm::showMessage,
                                        showBackButton = false,
                                        onOpenTrackingMap = { ord -> driverTrackingOrderId = ord.id },
                                    )
                                }
                            }
                        }

                        // ===== 4. CENTRAL ADMIN CONSOLE (لوحة الإدارة المركزية) =====
                        WaselAppMode.ADMIN -> {
                            val trackingOrder = adminTrackingOrderId?.let { id -> allOrders.firstOrNull { it.id == id } }
                            if (trackingOrder != null) {
                                OrderTrackingMapScreen(
                                    order = trackingOrder,
                                    driver = driverProfile,
                                    onBack = { adminTrackingOrderId = null },
                                    onAdvanceLivePreview = { id -> vm.advanceDriverLocationPreview(id) },
                                    onMarkDelivered = { ord -> vm.updateOrderStatus(ord, OrderStatus.DELIVERED, "", true) },
                                )
                            } else {
                                AdminDashboardScreen(
                                    config = config,
                                    stores = stores,
                                    drivers = listOf(driverProfile),
                                    driverPresence = driverPresence,
                                    orders = allOrders,
                                    categories = categories,
                                    coupons = coupons,
                                    zones = zones,
                                    ledger = ledger,
                                    tickets = tickets,
                                    onBack = { appMode = WaselAppMode.HUB },
                                    onSaveConfig = vm::adminSaveConfig,
                                    onSeedCategories = vm::adminSeedCategories,
                                    onUpdateStore = vm::adminUpdateStore,
                                    onUpdateDriver = vm::adminUpdateDriver,
                                    onSettleDriver = vm::adminSettleDriver,
                                    onAssignDriver = vm::adminAssignDriver,
                                    onSaveCoupon = vm::adminSaveCoupon,
                                    onSaveZone = vm::adminSaveZone,
                                    onReplyTicket = vm::adminReplyTicket,
                                    onSettleLedger = vm::adminSettleLedger,
                                    users = allUsers,
                                    fcmToken = fcmToken,
                                    notifyVendor = notifyVendor,
                                    notifyDriver = notifyDriver,
                                    notifyCustomer = notifyCustomer,
                                    onUpdateStoreCommission = vm::adminUpdateStoreCommission,
                                    onUpdateUserRole = vm::adminUpdateUserRole,
                                    onToggleUserSuspended = vm::adminToggleUserSuspended,
                                    onToggleTopicNotification = vm::toggleTopicNotification,
                                    onSendPushNotification = vm::sendPushNotification,
                                    onTrackOrderOnMap = { ord -> adminTrackingOrderId = ord.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
