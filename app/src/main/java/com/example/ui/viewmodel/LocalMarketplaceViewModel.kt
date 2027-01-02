package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingEngine
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.ApprovalStatus
import com.example.data.Banner
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.DeliveryType
import com.example.data.DeliveryZone
import com.example.data.DriverAvailability
import com.example.data.DriverPresence
import com.example.data.DriverProfile
import com.example.data.LedgerEntry
import com.example.data.LedgerType
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.PrefsRepository
import com.example.data.Product
import com.example.data.Review
import com.example.data.ReviewTarget
import com.example.data.SavedAddress
import com.example.data.Store
import com.example.data.StoreStatus
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.data.enumFromName
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Local reactive multi-vendor marketplace state store (active while Google Sign-In is disabled).
 * Synchronizes live in real time across Customer Home, Shopping Cart, Vendor Dashboard,
 * Delivery App, Orders Timeline, and Admin Console.
 */
class LocalMarketplaceViewModel(
    private val prefs: PrefsRepository,
    private val appContext: Context? = null,
) : ViewModel() {

    val currentUserId: String = "local_user"
    val userEmail: String = "preview@wasel.local"
    val isAdmin: Boolean = true

    val preferredLang: StateFlow<String> = prefs.preferredLang
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "ar")

    val fcmToken: StateFlow<String> = prefs.fcmToken
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val notifyVendor: StateFlow<Boolean> = prefs.notifyVendor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val notifyDriver: StateFlow<Boolean> = prefs.notifyDriver
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val notifyCustomer: StateFlow<Boolean> = prefs.notifyCustomer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    private val _appConfig = MutableStateFlow(AppConfig())
    val appConfig: StateFlow<AppConfig> = _appConfig.asStateFlow()

    private val _users = MutableStateFlow(seedUsers())
    val allUsers: StateFlow<List<UserProfile>> = _users.asStateFlow()

    init {
        refreshFcmRegistration()
    }

    fun refreshFcmRegistration() {
        NotificationHelper.fetchTokenAsync { token ->
            if (!token.isNullOrBlank()) {
                viewModelScope.launch { prefs.setFcmToken(token) }
            }
        }
        NotificationHelper.syncTopicSubscription("VENDOR", notifyVendor.value)
        NotificationHelper.syncTopicSubscription("DRIVER", notifyDriver.value)
        NotificationHelper.syncTopicSubscription("CUSTOMER", notifyCustomer.value)
    }

    private val _categories = MutableStateFlow(
        DEFAULT_CATEGORIES.mapIndexed { idx, seed ->
            Category(
                id = seed.slug,
                nameAr = seed.nameAr,
                nameEn = seed.nameEn,
                iconKey = seed.iconKey,
                sortOrder = idx.toLong(),
                active = true,
            )
        }
    )
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _banners = MutableStateFlow(emptyList<Banner>())
    val banners: StateFlow<List<Banner>> = _banners.asStateFlow()

    private val _coupons = MutableStateFlow(
        listOf(
            Coupon(id = "WASEL10", code = "WASEL10", discountPercent = 10.0, maxDiscount = 50.0, minOrder = 50.0, active = true),
            Coupon(id = "SAVE20", code = "SAVE20", discountPercent = 20.0, maxDiscount = 80.0, minOrder = 150.0, active = true),
        )
    )
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _zones = MutableStateFlow(
        listOf(
            DeliveryZone(id = "z_maadi", nameAr = "المعادي", nameEn = "Maadi", city = "القاهرة", deliveryFee = 20.0, driverPayout = 15.0, estimatedMinutes = 30L, active = true),
            DeliveryZone(id = "z_nasr", nameAr = "مدينة نصر", nameEn = "Nasr City", city = "القاهرة", deliveryFee = 25.0, driverPayout = 18.0, estimatedMinutes = 35L, active = true),
            DeliveryZone(id = "z_dokki", nameAr = "الدقي والمهندسين", nameEn = "Dokki", city = "الجيزة", deliveryFee = 22.0, driverPayout = 16.0, estimatedMinutes = 30L, active = true),
        )
    )
    val zones: StateFlow<List<DeliveryZone>> = _zones.asStateFlow()

    private val _userProfile = MutableStateFlow(
        UserProfile(
            id = currentUserId,
            userId = currentUserId,
            name = "مستخدم واصل",
            phone = "01000000000",
            email = userEmail,
            preferredLang = "ar",
            addresses = listOf(
                SavedAddress("المنزل", "شارع 9، المعادي، القاهرة", "z_maadi", 29.9602, 31.2569).toMap(),
                SavedAddress("العمل", "التجمع الخامس، القاهرة", "z_nasr", 30.0131, 31.4913).toMap(),
            ),
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _stores = MutableStateFlow(seedStores())
    val allStores: StateFlow<List<Store>> = _stores.asStateFlow()

    private val _products = MutableStateFlow(seedProducts())
    val allProducts: StateFlow<List<Product>> = _products.asStateFlow()

    private val _orders = MutableStateFlow(seedOrders())
    val allOrders: StateFlow<List<MarketplaceOrder>> = _orders.asStateFlow()

    private val _driverProfile = MutableStateFlow(
        DriverProfile(
            id = "driver_local",
            userId = currentUserId,
            name = "كريم محمود",
            phone = "01099887766",
            address = "المعادي، القاهرة",
            vehicleType = "MOTORCYCLE",
            vehiclePlate = "أ ب ج 482",
            payoutAccount = "01099887766 (Vodafone Cash)",
            zoneId = "z_maadi",
            availabilityStatus = DriverAvailability.AVAILABLE.name,
            approvalStatus = ApprovalStatus.APPROVED.name,
            activeOrderCount = 0L,
            completedDeliveries = 14L,
            totalEarnings = 230.0,
            unsettledBalance = 65.0,
            ratingAvg = 4.9,
            ratingCount = 28L,
            lastLat = 29.9620,
            lastLng = 31.2580,
        )
    )
    val driverProfile: StateFlow<DriverProfile> = _driverProfile.asStateFlow()

    private val _driverPresence = MutableStateFlow(
        listOf(
            DriverPresence(
                id = "driver_local",
                userId = currentUserId,
                displayName = "كريم محمود",
                zoneId = "z_maadi",
                availabilityStatus = DriverAvailability.AVAILABLE.name,
                approvalStatus = ApprovalStatus.APPROVED.name,
                activeOrderCount = 0L,
                lastLat = 29.9620,
                lastLng = 31.2580,
            )
        )
    )
    val driverPresence: StateFlow<List<DriverPresence>> = _driverPresence.asStateFlow()

    private val _ledger = MutableStateFlow(emptyList<LedgerEntry>())
    val ledger: StateFlow<List<LedgerEntry>> = _ledger.asStateFlow()

    private val _reviews = MutableStateFlow(emptyList<Review>())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _tickets = MutableStateFlow(emptyList<SupportTicket>())
    val tickets: StateFlow<List<SupportTicket>> = _tickets.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            AppNotification(
                id = "n1",
                recipientId = currentUserId,
                role = "VENDOR",
                title = "طلب وارد جديد #ORD101",
                body = "طلب جاهز للمتابعة في لوحة البائع وتجهيزه للدليفري",
                type = "NEW_ORDER",
                orderId = "ORD101",
                read = false,
            ),
            AppNotification(
                id = "n2",
                recipientId = currentUserId,
                role = "DRIVER",
                title = "طلب متاح للتوصيل #ORD102",
                body = "طلب من سوبر ماركت الخير بانتظار مندوب التوصيل",
                type = "AVAILABLE_ORDER",
                orderId = "ORD102",
                read = false,
            ),
        )
    )
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _selectedAddress = MutableStateFlow<SavedAddress?>(null)
    val selectedAddress: StateFlow<SavedAddress?> = _selectedAddress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() { _message.value = null }
    fun showMessage(text: String) { _message.value = text }

    fun toggleLanguage() {
        val next = if (preferredLang.value == "ar") "en" else "ar"
        viewModelScope.launch { prefs.setPreferredLang(next) }
    }

    // === CART ===
    fun addToCart(
        product: Product,
        store: Store,
        qty: Int = 1,
        option: String = "",
        addons: List<String> = emptyList(),
        note: String = "",
    ) {
        val current = _cart.value
        val existingStoreId = current.firstOrNull()?.store?.id
        if (existingStoreId != null && existingStoreId != store.id) {
            _cart.value = listOf(CartItem(product, store, qty.coerceAtLeast(1), option, addons, note))
            _appliedCoupon.value = null
            _message.value = if (preferredLang.value == "ar") "تم استبدال السلة بمنتجات من ${store.nameAr}" else "Cart replaced with ${store.nameEn}"
            return
        }
        val matchIdx = current.indexOfFirst {
            it.product.id == product.id && it.selectedOption == option && it.selectedAddons == addons
        }
        _cart.value = if (matchIdx >= 0) {
            current.toMutableList().also { list ->
                val old = list[matchIdx]
                list[matchIdx] = old.copy(qty = (old.qty + qty).coerceAtLeast(1))
            }
        } else {
            current + CartItem(product, store, qty.coerceAtLeast(1), option, addons, note)
        }
        _message.value = if (preferredLang.value == "ar") "تمت إضافة «${product.nameAr}» للسلة" else "Added ${product.nameEn} to cart"
    }

    fun updateCartQty(index: Int, delta: Int) {
        val list = _cart.value.toMutableList()
        if (index !in list.indices) return
        val newQty = list[index].qty + delta
        if (newQty <= 0) list.removeAt(index) else list[index] = list[index].copy(qty = newQty)
        _cart.value = list
        if (list.isEmpty()) _appliedCoupon.value = null
    }

    fun applyCouponCode(code: String) {
        val match = _coupons.value.firstOrNull { it.active && it.code.equals(code.trim(), ignoreCase = true) }
        if (match == null) {
            _appliedCoupon.value = null
            _message.value = if (preferredLang.value == "ar") "كود الخصم غير صالح (جرّب WASEL10)" else "Invalid coupon (try WASEL10)"
        } else {
            _appliedCoupon.value = match
            _message.value = if (preferredLang.value == "ar") "تم تطبيق خصم ${match.discountPercent.toInt()}%" else "Applied ${match.discountPercent.toInt()}% discount"
        }
    }

    fun reorderFromOrder(order: MarketplaceOrder) {
        val store = _stores.value.firstOrNull { it.id == order.storeId } ?: return
        val matched = order.items.mapNotNull { itemMap ->
            val pid = itemMap["productId"] as? String ?: return@mapNotNull null
            val product = _products.value.firstOrNull { it.id == pid } ?: return@mapNotNull null
            val qty = (itemMap["qty"] as? Number)?.toInt() ?: 1
            CartItem(product = product, store = store, qty = qty.coerceAtLeast(1))
        }
        if (matched.isNotEmpty()) {
            _cart.value = matched
            _message.value = "تمت إعادة إضافة المنتجات إلى السلة"
        }
    }

    // === CUSTOMER ACTIONS ===
    fun placeCurrentOrder(
        notes: String,
        phoneOverride: String,
        addressOverride: String,
        lat: Double,
        lng: Double,
        onDone: () -> Unit,
    ) {
        val items = _cart.value
        if (items.isEmpty()) return
        val store = items.first().store
        val profile = _userProfile.value
        val addr = addressOverride.ifBlank { _selectedAddress.value?.details ?: profile.parsedAddresses().firstOrNull()?.details ?: "المعادي، القاهرة" }
        val zone = _zones.value.firstOrNull { it.id == store.zoneId }
        val subtotal = items.sumOf { it.product.price * it.qty }
        val deliveryFee = zone?.deliveryFee ?: store.deliveryFee
        val driverPayout = zone?.driverPayout ?: _appConfig.value.defaultDriverPayout
        val deliveryType = enumFromName(store.deliveryType, DeliveryType.PLATFORM)
        val breakdown = AccountingEngine.calculateOrderTotals(
            subtotal = subtotal,
            coupon = _appliedCoupon.value,
            deliveryFee = deliveryFee,
            commissionPercent = store.effectiveCommission(_appConfig.value.commissionPercent),
            driverPayout = driverPayout,
            deliveryType = deliveryType,
        )
        val newOrderId = "ORD${(100..999).random()}"
        val newOrder = MarketplaceOrder(
            id = newOrderId,
            customerId = currentUserId,
            customerName = profile.name,
            customerPhone = phoneOverride.ifBlank { profile.phone },
            deliveryAddress = addr,
            customerLat = if (lat != 0.0) lat else 29.9602,
            customerLng = if (lng != 0.0) lng else 31.2569,
            storeId = store.id,
            storeOwnerId = store.ownerId,
            storeName = store.nameAr,
            storeLat = store.latitude,
            storeLng = store.longitude,
            driverId = "",
            deliveryType = deliveryType.name,
            zoneId = store.zoneId,
            items = items.map { it.toOrderMap() },
            subtotal = breakdown.subtotal,
            discount = breakdown.discount,
            couponCode = _appliedCoupon.value?.code.orEmpty(),
            deliveryFee = breakdown.deliveryFee,
            commissionAmount = breakdown.commissionAmount,
            vendorNet = breakdown.vendorNet,
            driverPayout = breakdown.driverPayout,
            total = breakdown.total,
            paymentMethod = "CASH_ON_DELIVERY",
            paymentStatus = PaymentStatus.PENDING.name,
            notes = notes,
            status = OrderStatus.PENDING.name,
        )
        _orders.update { listOf(newOrder) + it }
        dispatchNotification(
            role = "VENDOR",
            title = "طلب جديد وارد #$newOrderId",
            body = "${store.nameAr} — ${AccountingEngine.formatMoney(breakdown.total, true)}",
            type = "NEW_ORDER",
            orderId = newOrderId,
        )
        _cart.value = emptyList()
        _appliedCoupon.value = null
        _message.value = "تم إرسال الطلب #$newOrderId — تم تنبيه البائع!"
        onDone()
    }

    fun selectAddress(addr: SavedAddress) { _selectedAddress.value = addr }
    fun updateProfile(name: String, phone: String) {
        _userProfile.update { it.copy(name = name.ifBlank { it.name }, phone = phone) }
        _message.value = "تم تحديث البيانات"
    }
    fun saveAddress(addr: SavedAddress) {
        _userProfile.update { profile ->
            profile.copy(addresses = (profile.parsedAddresses() + addr).take(10).map { it.toMap() })
        }
        _message.value = "تم حفظ العنوان"
    }
    fun toggleFavoriteStore(storeId: String) {
        _userProfile.update { p ->
            val updated = if (storeId in p.favoriteStoreIds) p.favoriteStoreIds - storeId else p.favoriteStoreIds + storeId
            p.copy(favoriteStoreIds = updated)
        }
    }
    fun toggleFavoriteProduct(productId: String) {
        _userProfile.update { p ->
            val updated = if (productId in p.favoriteProductIds) p.favoriteProductIds - productId else p.favoriteProductIds + productId
            p.copy(favoriteProductIds = updated)
        }
    }
    fun submitReview(orderId: String, targetType: ReviewTarget, targetId: String, rating: Int, comment: String) {
        _reviews.update {
            listOf(
                Review(
                    id = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    userName = _userProfile.value.name,
                    orderId = orderId,
                    targetType = targetType.name,
                    targetId = targetId,
                    rating = rating.toLong(),
                    comment = comment,
                )
            ) + it
        }
        _message.value = "شكراً لتقييمك!"
    }
    fun createTicket(orderId: String, subject: String, msg: String) {
        _tickets.update {
            listOf(
                SupportTicket(
                    id = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    userName = _userProfile.value.name,
                    orderId = orderId,
                    subject = subject,
                    message = msg,
                    status = TicketStatus.OPEN.name,
                )
            ) + it
        }
        _message.value = "تم إرسال الشكوى"
    }
    fun markNotificationRead(id: String) {
        _notifications.update { list -> list.map { if (it.id == id) it.copy(read = true) else it } }
    }

    // === ORDER STATUS SYNC (Customer <-> Vendor <-> Delivery) ===
    fun updateOrderStatus(order: MarketplaceOrder, newStatus: OrderStatus, reason: String = "", collected: Boolean = false) {
        _orders.update { list ->
            list.map {
                if (it.id == order.id) {
                    val newDriverLat = when (newStatus) {
                        OrderStatus.DRIVER_ASSIGNED -> it.storeLat * 0.85 + _driverProfile.value.lastLat * 0.15
                        OrderStatus.PICKED_UP -> it.storeLat * 0.78 + it.customerLat * 0.22
                        OrderStatus.ON_THE_WAY -> it.storeLat * 0.35 + it.customerLat * 0.65
                        OrderStatus.DELIVERED -> it.customerLat
                        else -> it.driverLat
                    }
                    val newDriverLng = when (newStatus) {
                        OrderStatus.DRIVER_ASSIGNED -> it.storeLng * 0.85 + _driverProfile.value.lastLng * 0.15
                        OrderStatus.PICKED_UP -> it.storeLng * 0.78 + it.customerLng * 0.22
                        OrderStatus.ON_THE_WAY -> it.storeLng * 0.35 + it.customerLng * 0.65
                        OrderStatus.DELIVERED -> it.customerLng
                        else -> it.driverLng
                    }
                    it.copy(
                        status = newStatus.name,
                        driverLat = newDriverLat,
                        driverLng = newDriverLng,
                        rejectReason = if (reason.isNotBlank()) reason else it.rejectReason,
                        paymentStatus = if (collected || newStatus == OrderStatus.DELIVERED) PaymentStatus.COLLECTED.name else it.paymentStatus,
                    )
                } else it
            }
        }
        if (newStatus == OrderStatus.DELIVERED) {
            _ledger.update { list ->
                if (list.any { it.orderId == order.id }) list else listOf(
                    LedgerEntry(
                        id = "led_${order.id}",
                        orderId = order.id,
                        storeId = order.storeId,
                        storeOwnerId = order.storeOwnerId,
                        driverId = order.driverId,
                        type = LedgerType.ORDER_SALE.name,
                        amount = order.total,
                        grossAmount = order.subtotal,
                        commissionAmount = order.commissionAmount,
                        vendorNet = order.vendorNet,
                        driverPayout = order.driverPayout,
                        status = "RECORDED",
                        note = "تحصيل نقدي عند التسليم",
                        recordedBy = currentUserId,
                    )
                ) + list
            }
            _driverProfile.update { d ->
                d.copy(
                    completedDeliveries = d.completedDeliveries + 1L,
                    totalEarnings = d.totalEarnings + order.driverPayout,
                    unsettledBalance = d.unsettledBalance + order.driverPayout,
                )
            }
            _message.value = "تم تحديث الطلب #${order.id} إلى «تم التوصيل» وإضافة الأجرة لأرباحك!"
        } else {
            _message.value = "تم تحديث حالة الطلب #${order.id}"
        }

        if (newStatus == OrderStatus.WAITING_FOR_DRIVER) {
            dispatchNotification(
                role = "DRIVER",
                title = "طلب متاح للتوصيل #${order.id}",
                body = "${order.storeName} → ${order.deliveryAddress} (الأجرة: ${AccountingEngine.formatMoney(order.driverPayout, true)})",
                type = "AVAILABLE_ORDER",
                orderId = order.id,
            )
        }
        val customerStatusAr = when (newStatus) {
            OrderStatus.ACCEPTED -> "قبل المتجر طلبك"
            OrderStatus.PREPARING -> "جاري تجهيز طلبك الآن"
            OrderStatus.READY -> "طلبك جاهز للاستلام"
            OrderStatus.WAITING_FOR_DRIVER -> "جاري البحث عن أقرب مندوب"
            OrderStatus.DRIVER_ASSIGNED -> "تم تعيين مندوب لاستلام طلبك"
            OrderStatus.PICKED_UP -> "استلم المندوب طلبك من المتجر"
            OrderStatus.ON_THE_WAY -> "المندوب في الطريق إليك الآن!"
            OrderStatus.DELIVERED -> "تم توصيل طلبك بنجاح"
            OrderStatus.CANCELLED -> "تم إلغاء الطلب"
            else -> "تم تحديث حالة الطلب"
        }
        dispatchNotification(
            role = "CUSTOMER",
            title = "تحديث الطلب #${order.id}",
            body = "${order.storeName}: $customerStatusAr",
            type = "ORDER_STATUS",
            orderId = order.id,
        )
    }

    private fun dispatchNotification(
        role: String,
        title: String,
        body: String,
        type: String,
        orderId: String,
    ) {
        val enabled = when (role.uppercase()) {
            "VENDOR" -> notifyVendor.value
            "DRIVER" -> notifyDriver.value
            else -> notifyCustomer.value
        }
        _notifications.update {
            listOf(
                AppNotification(
                    id = UUID.randomUUID().toString(),
                    recipientId = currentUserId,
                    role = role.uppercase(),
                    title = title,
                    body = body,
                    type = type,
                    orderId = orderId,
                )
            ) + it
        }
        if (enabled && appContext != null) {
            NotificationHelper.showOrderNotification(
                context = appContext,
                title = title,
                body = body,
                role = role,
                orderId = orderId,
            )
        }
    }

    fun advanceDriverLocationPreview(orderId: String) {
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return
        val status = order.parsedStatus()
        if (status.isTerminal()) return

        val startLat = if (order.driverLat != 0.0) order.driverLat else order.storeLat
        val startLng = if (order.driverLng != 0.0) order.driverLng else order.storeLng
        val nextLat = startLat + (order.customerLat - startLat) * 0.42
        val nextLng = startLng + (order.customerLng - startLng) * 0.42
        val remainingKm = com.example.data.DispatchEngine.haversineKm(nextLat, nextLng, order.customerLat, order.customerLng)

        val nextStatus = when {
            remainingKm < 0.12 -> OrderStatus.DELIVERED
            status in listOf(OrderStatus.PENDING, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.WAITING_FOR_DRIVER, OrderStatus.DRIVER_ASSIGNED) ->
                OrderStatus.PICKED_UP
            status == OrderStatus.PICKED_UP -> OrderStatus.ON_THE_WAY
            else -> OrderStatus.ON_THE_WAY
        }
        _orders.update { list ->
            list.map {
                if (it.id == orderId) {
                    it.copy(
                        driverId = it.driverId.ifBlank { currentUserId },
                        driverName = it.driverName.ifBlank { _driverProfile.value.name },
                        driverPhone = it.driverPhone.ifBlank { _driverProfile.value.phone },
                        driverLat = if (nextStatus == OrderStatus.DELIVERED) it.customerLat else nextLat,
                        driverLng = if (nextStatus == OrderStatus.DELIVERED) it.customerLng else nextLng,
                        status = nextStatus.name,
                        paymentStatus = if (nextStatus == OrderStatus.DELIVERED) PaymentStatus.COLLECTED.name else it.paymentStatus,
                    )
                } else it
            }
        }
        _driverProfile.update {
            it.copy(
                lastLat = if (nextStatus == OrderStatus.DELIVERED) order.customerLat else nextLat,
                lastLng = if (nextStatus == OrderStatus.DELIVERED) order.customerLng else nextLng,
            )
        }
        if (nextStatus != status) {
            dispatchNotification(
                role = "CUSTOMER",
                title = "تحديث موقع المندوب #${order.id}",
                body = if (nextStatus == OrderStatus.DELIVERED) "وصل المندوب وتم التوصيل بنجاح" else "المندوب يقترب منك (${remainingKm} km)",
                type = "DRIVER_LOCATION",
                orderId = order.id,
            )
        }
    }

    // === VENDOR ACTIONS ===
    fun registerStore(store: Store) {
        val created = store.copy(
            id = "store_${System.currentTimeMillis()}",
            ownerId = currentUserId,
            status = StoreStatus.APPROVED.name,
            openNow = true,
        )
        _stores.update { listOf(created) + it }
        _message.value = "تم تسجيل المتجر «${created.nameAr}» وتفعيله مباشرة"
    }

    fun toggleStoreOpen(storeId: String, openNow: Boolean) {
        _stores.update { list -> list.map { if (it.id == storeId) it.copy(openNow = openNow) else it } }
    }

    fun updateStoreLogoOrCover(storeId: String, logo: String?, cover: String?) {
        _stores.update { list ->
            list.map {
                if (it.id == storeId) it.copy(
                    logoUrl = logo ?: it.logoUrl,
                    coverUrl = cover ?: it.coverUrl,
                ) else it
            }
        }
        _message.value = "تم تحديث صور المتجر"
    }

    fun saveProduct(product: Product) {
        if (product.id.isBlank()) {
            val created = product.copy(id = "prod_${System.currentTimeMillis()}", ownerId = currentUserId)
            _products.update { listOf(created) + it }
            _message.value = "تم إضافة المنتج «${created.nameAr}» ويظهر الآن للعملاء"
        } else {
            _products.update { list -> list.map { if (it.id == product.id) product else it } }
            _message.value = "تم تحديث المنتج «${product.nameAr}» وتعديل السعر فوراً"
        }
    }

    fun toggleProductAvailability(productId: String, available: Boolean) {
        _products.update { list -> list.map { if (it.id == productId) it.copy(available = available) else it } }
    }

    fun updateStoreDetails(
        storeId: String,
        nameAr: String,
        descriptionAr: String,
        phone: String,
        address: String,
        deliveryFee: Double,
        minOrder: Double,
        estimatedMinutes: Long,
        deliveryType: String,
    ) {
        _stores.update { list ->
            list.map {
                if (it.id == storeId) it.copy(
                    nameAr = nameAr.trim().ifBlank { it.nameAr },
                    nameEn = nameAr.trim().ifBlank { it.nameEn },
                    descriptionAr = descriptionAr.trim(),
                    phone = phone.trim(),
                    address = address.trim().ifBlank { it.address },
                    deliveryFee = deliveryFee.coerceAtLeast(0.0),
                    minOrder = minOrder.coerceAtLeast(0.0),
                    estimatedMinutes = estimatedMinutes.coerceIn(5L, 240L),
                    deliveryType = deliveryType,
                ) else it
            }
        }
        _message.value = "تم تحديث بيانات المتجر وإعدادات التوصيل بنجاح"
    }

    fun adjustProductStock(productId: String, delta: Long) {
        _products.update { list ->
            list.map {
                if (it.id == productId) {
                    val nextStock = (it.stock + delta).coerceAtLeast(0L)
                    it.copy(stock = nextStock, available = if (nextStock == 0L) false else it.available)
                } else it
            }
        }
    }

    fun duplicateProduct(productId: String) {
        val src = _products.value.firstOrNull { it.id == productId } ?: return
        val copy = src.copy(
            id = "prod_${System.currentTimeMillis()}",
            nameAr = "${src.nameAr} (نسخة)",
            nameEn = "${src.nameEn} (Copy)",
        )
        _products.update { listOf(copy) + it }
        _message.value = "تم نسخ المنتج «${src.nameAr}»"
    }

    fun deleteProduct(productId: String) {
        _products.update { list -> list.filterNot { it.id == productId } }
        _cart.update { list -> list.filterNot { it.product.id == productId } }
        _message.value = "تم حذف المنتج"
    }

    // === DRIVER ACTIONS ===
    fun setDriverAvailability(availability: DriverAvailability, lat: Double? = null, lng: Double? = null) {
        _driverProfile.update { d ->
            d.copy(
                availabilityStatus = availability.name,
                lastLat = lat ?: d.lastLat,
                lastLng = lng ?: d.lastLng,
            )
        }
        _driverPresence.update { list ->
            list.map {
                it.copy(
                    availabilityStatus = availability.name,
                    lastLat = lat ?: it.lastLat,
                    lastLng = lng ?: it.lastLng,
                )
            }
        }
        _message.value = if (availability == DriverAvailability.OFFLINE) "تم إيقاف العمل مؤقتاً" else "أنت الآن متاح لاستلام الطلبات"
    }

    fun claimOrder(orderId: String) {
        val drv = _driverProfile.value
        _orders.update { list ->
            list.map {
                if (it.id == orderId && it.driverId.isBlank()) {
                    it.copy(
                        driverId = currentUserId,
                        driverName = drv.name,
                        driverPhone = drv.phone,
                        driverLat = if (drv.lastLat != 0.0) drv.lastLat else it.storeLat,
                        driverLng = if (drv.lastLng != 0.0) drv.lastLng else it.storeLng,
                        status = OrderStatus.DRIVER_ASSIGNED.name,
                    )
                } else it
            }
        }
        dispatchNotification(
            role = "CUSTOMER",
            title = "تم تعيين مندوب لطلبك #$orderId",
            body = "المندوب ${drv.name} في طريقه لاستلام طلبك من المتجر",
            type = "DRIVER_ASSIGNED",
            orderId = orderId,
        )
        _message.value = "تم قبول طلب التوصيل #$orderId!"
    }

    fun declineOrder(order: MarketplaceOrder, reason: String) {
        _orders.update { list ->
            list.map {
                if (it.id == order.id) {
                    it.copy(driverId = "", status = OrderStatus.WAITING_FOR_DRIVER.name, rejectReason = reason)
                } else it
            }
        }
        _message.value = "تم إعادة الطلب إلى قائمة الطلبات المتاحة"
    }

    // === ADMIN ACTIONS ===
    fun adminSaveConfig(config: AppConfig) {
        _appConfig.value = config
        _message.value = "تم تحديث الهوية التجارية فوراً"
    }
    fun adminSeedCategories() { _message.value = "الـ 21 قسماً مفعلة بالفعل" }
    fun adminUpdateStore(storeId: String, status: StoreStatus, featured: Boolean, deliveryType: DeliveryType) {
        _stores.update { list ->
            list.map { if (it.id == storeId) it.copy(status = status.name, featured = featured, deliveryType = deliveryType.name) else it }
        }
        _message.value = "تم تحديث المتجر"
    }
    fun adminUpdateDriver(driverId: String, status: ApprovalStatus) {
        _driverProfile.update { it.copy(approvalStatus = status.name) }
        _message.value = "تم تحديث حالة المندوب"
    }
    fun adminSettleDriver(driver: DriverProfile) {
        _driverProfile.update { it.copy(unsettledBalance = 0.0) }
        _message.value = "تمت تسوية مستحقات المندوب"
    }
    fun adminAssignDriver(orderId: String, driverId: String) {
        val drv = _driverProfile.value
        _orders.update { list ->
            list.map {
                if (it.id == orderId) {
                    it.copy(
                        driverId = driverId,
                        driverName = drv.name,
                        driverPhone = drv.phone,
                        driverLat = if (drv.lastLat != 0.0) drv.lastLat else it.storeLat,
                        driverLng = if (drv.lastLng != 0.0) drv.lastLng else it.storeLng,
                        status = OrderStatus.DRIVER_ASSIGNED.name,
                    )
                } else it
            }
        }
        dispatchNotification(
            role = "DRIVER",
            title = "تم إسناد طلب جديد لك #$orderId",
            body = "راجع تبويب طلباتي لبدء الاستلام والتوصيل",
            type = "DRIVER_ASSIGNED",
            orderId = orderId,
        )
        _message.value = "تم تعيين المندوب للطلب #$orderId"
    }
    fun adminUpdateStoreCommission(storeId: String, commissionPercent: Double) {
        _stores.update { list ->
            list.map { if (it.id == storeId) it.copy(commissionPercent = commissionPercent) else it }
        }
        _message.value = if (commissionPercent < 0.0) "تمت إعادة المتجر إلى العمولة العامة للمنصة" else "تم تحديث عمولة المتجر إلى $commissionPercent%"
    }
    fun adminUpdateUserRole(userId: String, role: String) {
        _users.update { list ->
            list.map { if (it.userId == userId || it.id == userId) it.copy(role = role.uppercase()) else it }
        }
        _message.value = "تم تحديث صلاحية المستخدم إلى $role"
    }
    fun adminToggleUserSuspended(userId: String, suspended: Boolean) {
        _users.update { list ->
            list.map { if (it.userId == userId || it.id == userId) it.copy(suspended = suspended) else it }
        }
        _message.value = if (suspended) "تم إيقاف حساب المستخدم" else "تم إعادة تفعيل حساب المستخدم"
    }
    fun toggleTopicNotification(role: String, enabled: Boolean) {
        viewModelScope.launch { prefs.setRoleNotificationEnabled(role, enabled) }
        NotificationHelper.syncTopicSubscription(role, enabled)
        _message.value = if (enabled) "تم تفعيل إشعارات $role" else "تم إيقاف إشعارات $role"
    }
    fun sendPushNotification(role: String, title: String, body: String) {
        dispatchNotification(role = role, title = title, body = body, type = "ADMIN_BROADCAST", orderId = "")
        _message.value = "تم إرسال الإشعار الفوري إلى $role!"
    }
    fun adminSaveCoupon(code: String, pct: Double, max: Double, min: Double, active: Boolean) {
        val clean = code.trim().uppercase()
        _coupons.update { it + Coupon(id = clean, code = clean, discountPercent = pct, maxDiscount = max, minOrder = min, active = active) }
        _message.value = "تم إضافة الكوبون $clean"
    }
    fun adminSaveZone(name: String, city: String, fee: Double, payout: Double, eta: Long) {
        _zones.update { it + DeliveryZone(id = "z_${System.currentTimeMillis()}", nameAr = name, nameEn = name, city = city, deliveryFee = fee, driverPayout = payout, estimatedMinutes = eta, active = true) }
        _message.value = "تم إضافة منطقة التوصيل"
    }
    fun adminReplyTicket(ticketId: String, status: TicketStatus, reply: String) {
        _tickets.update { list -> list.map { if (it.id == ticketId) it.copy(status = status.name, adminReply = reply) else it } }
        _message.value = "تم إرسال الرد"
    }
    fun adminSettleLedger(entryId: String) {
        _ledger.update { list -> list.map { if (it.id == entryId) it.copy(status = "SETTLED") else it } }
        _message.value = "تمت تسوية القيد"
    }

    private fun seedUsers(): List<UserProfile> = listOf(
        UserProfile(id = "u_admin", userId = "u_admin", name = "أحمد القرني", phone = "01000000001", email = "ahmdmhmdqrany11@gmail.com", role = "ADMIN"),
        UserProfile(id = "local_user", userId = "local_user", name = "سارة علي", phone = "01022334455", email = "sara.ali@wasel.local", role = "CUSTOMER"),
        UserProfile(id = "u_vendor1", userId = "u_vendor1", name = "محمد فؤاد", phone = "01012345678", email = "nile.grill@wasel.local", role = "VENDOR"),
        UserProfile(id = "u_vendor2", userId = "u_vendor2", name = "هاني عبدالرحمن", phone = "01087654321", email = "alkheir@wasel.local", role = "VENDOR"),
        UserProfile(id = "u_driver1", userId = "u_driver1", name = "كريم محمود", phone = "01099887766", email = "kareem.driver@wasel.local", role = "DRIVER"),
    )

    private fun seedStores(): List<Store> = listOf(
        Store(
            id = "s_nile",
            ownerId = currentUserId,
            nameAr = "مطعم مشويات النيل",
            nameEn = "Nile Grill Kitchen",
            descriptionAr = "شاورما، مشويات فحم، ووجبات عائلية طازجة تصل ساخنة",
            categoryId = "restaurants",
            phone = "01012345678",
            address = "شارع 9، المعادي",
            zoneId = "z_maadi",
            latitude = 29.9612,
            longitude = 31.2580,
            deliveryType = DeliveryType.PLATFORM.name,
            deliveryFee = 20.0,
            minOrder = 50.0,
            estimatedMinutes = 25L,
            ratingAvg = 4.8,
            ratingCount = 240L,
            openNow = true,
            featured = true,
            status = StoreStatus.APPROVED.name,
        ),
        Store(
            id = "s_kheir",
            ownerId = currentUserId,
            nameAr = "سوبر ماركت الخير الطازج",
            nameEn = "Al-Kheir Fresh Market",
            descriptionAr = "خضروات وفاكهة طازجة، ألبان، ومستلزمات المنزل اليومية",
            categoryId = "supermarket",
            phone = "01087654321",
            address = "ميدان الحرية، المعادي",
            zoneId = "z_maadi",
            latitude = 29.9645,
            longitude = 31.2610,
            deliveryType = DeliveryType.PLATFORM.name,
            deliveryFee = 15.0,
            minOrder = 60.0,
            estimatedMinutes = 20L,
            ratingAvg = 4.7,
            ratingCount = 185L,
            openNow = true,
            featured = true,
            status = StoreStatus.APPROVED.name,
        ),
        Store(
            id = "s_shifa",
            ownerId = currentUserId,
            nameAr = "صيدلية الشفاء الحديثة",
            nameEn = "Al-Shifa Pharmacy",
            descriptionAr = "أدوية، فيتامينات، مستحضرات عناية بالبشرة وتوصيل سريع",
            categoryId = "pharmacy",
            phone = "01122334455",
            address = "شارع التحرير، الدقي",
            zoneId = "z_dokki",
            latitude = 30.0385,
            longitude = 31.2121,
            deliveryType = DeliveryType.PLATFORM.name,
            deliveryFee = 18.0,
            minOrder = 40.0,
            estimatedMinutes = 25L,
            ratingAvg = 4.9,
            ratingCount = 98L,
            openNow = true,
            featured = false,
            status = StoreStatus.APPROVED.name,
        ),
        Store(
            id = "s_style",
            ownerId = currentUserId,
            nameAr = "متجر ستايل آند تك",
            nameEn = "Style & Tech Store",
            descriptionAr = "ملابس عصرية، أحذية رياضية، عطور، وإكسسوارات الهواتف",
            categoryId = "clothing",
            phone = "01233445566",
            address = "عباس العقاد، مدينة نصر",
            zoneId = "z_nasr",
            latitude = 30.0561,
            longitude = 31.3396,
            deliveryType = DeliveryType.PLATFORM.name,
            deliveryFee = 25.0,
            minOrder = 100.0,
            estimatedMinutes = 40L,
            ratingAvg = 4.6,
            ratingCount = 74L,
            openNow = true,
            featured = true,
            status = StoreStatus.APPROVED.name,
        ),
    )

    private fun seedProducts(): List<Product> = listOf(
        Product(
            id = "p_1", storeId = "s_nile", ownerId = currentUserId, categoryId = "restaurants",
            nameAr = "وجبة شاورما دجاج عربي", nameEn = "Arabic Chicken Shawarma Meal",
            descriptionAr = "ساندوتش شاورما مقطع مع بطاطس مقرمشة وثومية ومخلل",
            price = 115.0, originalPrice = 140.0, stock = 40L, available = true, bestseller = true,
            options = listOf("عادي", "حار", "دبل"), addons = listOf("ثومية إضافية", "جبنة شيدر", "بيبسي"),
        ),
        Product(
            id = "p_2", storeId = "s_nile", ownerId = currentUserId, categoryId = "restaurants",
            nameAr = "بوكس مشويات عائلي", nameEn = "Family Grill Box",
            descriptionAr = "كفتة، شيش طاووق، أرز بسمتي، سلطات وخبز ساخن",
            price = 390.0, originalPrice = 460.0, stock = 18L, available = true, bestseller = true,
            options = listOf("وسط (3 أفراد)", "كبير (5 أفراد)"), addons = listOf("طحينة", "بطاطس كبيرة"),
        ),
        Product(
            id = "p_3", storeId = "s_nile", ownerId = currentUserId, categoryId = "drinks",
            nameAr = "عصير ليمون بالنعناع طازج", nameEn = "Fresh Mint Lemonade",
            descriptionAr = "كوب بارد منعش محضر يومياً",
            price = 35.0, originalPrice = 0.0, stock = 60L, available = true,
        ),
        Product(
            id = "p_4", storeId = "s_kheir", ownerId = currentUserId, categoryId = "supermarket",
            nameAr = "سلة خضار وفاكهة طازجة", nameEn = "Fresh Produce Basket",
            descriptionAr = "طماطم، خيار، برتقال، أفوكادو وخبز طازج (3 كجم)",
            price = 165.0, originalPrice = 195.0, stock = 25L, available = true, bestseller = true,
        ),
        Product(
            id = "p_5", storeId = "s_kheir", ownerId = currentUserId, categoryId = "supermarket",
            nameAr = "حليب طبيعي كامل الدسم 1 لتر", nameEn = "Whole Fresh Milk 1L",
            descriptionAr = "مزارع طبيعية بدون مواد حافظة",
            price = 48.0, originalPrice = 0.0, stock = 80L, available = true,
        ),
        Product(
            id = "p_6", storeId = "s_shifa", ownerId = currentUserId, categoryId = "pharmacy",
            nameAr = "فيتامين سي فوار (20 قرص)", nameEn = "Vitamin C Effervescent 20 tabs",
            descriptionAr = "مكمل غذائي لدعم المناعة اليومية",
            price = 85.0, originalPrice = 95.0, stock = 50L, available = true, bestseller = true,
        ),
        Product(
            id = "p_7", storeId = "s_style", ownerId = currentUserId, categoryId = "clothing",
            nameAr = "سنيكرز أبيض كلاسيك", nameEn = "Classic White Sneakers",
            descriptionAr = "تصميم مريح يومي خامة عالية الجودة",
            price = 690.0, originalPrice = 850.0, stock = 12L, available = true, bestseller = true,
            options = listOf("40", "41", "42", "43", "44"),
        ),
        Product(
            id = "p_8", storeId = "s_style", ownerId = currentUserId, categoryId = "electronics",
            nameAr = "سماعة بلوتوث لاسلكية", nameEn = "Wireless Earbuds Pro",
            descriptionAr = "عزل ضوضاء وبطارية حتى 24 ساعة",
            price = 520.0, originalPrice = 640.0, stock = 15L, available = true,
        ),
    )

    private fun seedOrders(): List<MarketplaceOrder> = listOf(
        MarketplaceOrder(
            id = "ORD101",
            customerId = currentUserId,
            customerName = "سارة علي",
            customerPhone = "01022334455",
            deliveryAddress = "شارع 105، المعادي",
            customerLat = 29.9585,
            customerLng = 31.2602,
            storeId = "s_nile",
            storeOwnerId = currentUserId,
            storeName = "مطعم مشويات النيل",
            storeLat = 29.9612,
            storeLng = 31.2580,
            driverId = "",
            deliveryType = DeliveryType.PLATFORM.name,
            zoneId = "z_maadi",
            items = listOf(mapOf("productId" to "p_1", "name" to "وجبة شاورما دجاج عربي", "qty" to 2, "unitPrice" to 115.0)),
            subtotal = 230.0,
            discount = 0.0,
            deliveryFee = 20.0,
            commissionAmount = 23.0,
            vendorNet = 207.0,
            driverPayout = 15.0,
            total = 250.0,
            paymentMethod = "CASH_ON_DELIVERY",
            paymentStatus = PaymentStatus.PENDING.name,
            status = OrderStatus.PENDING.name,
        ),
        MarketplaceOrder(
            id = "ORD102",
            customerId = currentUserId,
            customerName = "أحمد حسن",
            customerPhone = "01155667788",
            deliveryAddress = "ميدان دجلة، المعادي",
            customerLat = 29.9560,
            customerLng = 31.2720,
            storeId = "s_kheir",
            storeOwnerId = currentUserId,
            storeName = "سوبر ماركت الخير الطازج",
            storeLat = 29.9645,
            storeLng = 31.2610,
            driverId = "",
            deliveryType = DeliveryType.PLATFORM.name,
            zoneId = "z_maadi",
            items = listOf(
                mapOf("productId" to "p_4", "name" to "سلة خضار وفاكهة طازجة", "qty" to 1, "unitPrice" to 165.0),
                mapOf("productId" to "p_5", "name" to "حليب طبيعي كامل الدسم 1 لتر", "qty" to 2, "unitPrice" to 48.0),
            ),
            subtotal = 261.0,
            discount = 0.0,
            deliveryFee = 15.0,
            commissionAmount = 26.1,
            vendorNet = 234.9,
            driverPayout = 15.0,
            total = 276.0,
            paymentMethod = "CASH_ON_DELIVERY",
            paymentStatus = PaymentStatus.PENDING.name,
            status = OrderStatus.WAITING_FOR_DRIVER.name,
        ),
    )
}
