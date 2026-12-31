package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.ApprovalStatus
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.Banner
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.DeliveryType
import com.example.data.DeliveryZone
import com.example.data.DriverAvailability
import com.example.data.DriverPresence
import com.example.data.DriverProfile
import com.example.data.LedgerEntry
import com.example.data.MarketplaceOrder
import com.example.data.MarketplaceRepository
import com.example.data.OrderStatus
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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MarketplaceViewModel(
    private val repo: MarketplaceRepository,
    private val prefs: PrefsRepository,
    val currentUserId: String,
    val userEmail: String,
    val emailVerified: Boolean,
) : ViewModel() {

    val isAdmin: Boolean = emailVerified && userEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

    private fun <T> Flow<T>.safeState(initial: T, tag: String): StateFlow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w("WaselVM", "Stream [$tag] error: ${(fsError ?: error).message}")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val preferredLang: StateFlow<String> = prefs.preferredLang
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "ar")

    val appConfig: StateFlow<AppConfig> = repo.observeAppConfig().safeState(AppConfig(), "appConfig")
    val categories: StateFlow<List<Category>> = repo.observeCategories().safeState(emptyList(), "categories")
    val banners: StateFlow<List<Banner>> = repo.observeBanners().safeState(emptyList(), "banners")
    val coupons: StateFlow<List<Coupon>> = repo.observeCoupons().safeState(emptyList(), "coupons")
    val zones: StateFlow<List<DeliveryZone>> = repo.observeZones().safeState(emptyList(), "zones")

    val userProfile: StateFlow<UserProfile?> = repo.observeUserProfile(currentUserId).safeState(null, "profile")
    val approvedStores: StateFlow<List<Store>> = repo.observeApprovedStores().safeState(emptyList(), "stores")
    val availableProducts: StateFlow<List<Product>> = repo.observeAvailableProducts().safeState(emptyList(), "products")
    val customerOrders: StateFlow<List<MarketplaceOrder>> = repo.observeCustomerOrders(currentUserId).safeState(emptyList(), "customerOrders")
    val reviews: StateFlow<List<Review>> = repo.observeReviews().safeState(emptyList(), "reviews")
    val myTickets: StateFlow<List<SupportTicket>> = repo.observeMyTickets(currentUserId).safeState(emptyList(), "myTickets")
    val notifications: StateFlow<List<AppNotification>> = repo.observeMyNotifications(currentUserId).safeState(emptyList(), "notifications")

    // Vendor streams
    val myStores: StateFlow<List<Store>> = repo.observeMyStores(currentUserId).safeState(emptyList(), "myStores")
    val myProducts: StateFlow<List<Product>> = repo.observeMyProducts(currentUserId).safeState(emptyList(), "myProducts")
    val vendorOrders: StateFlow<List<MarketplaceOrder>> = repo.observeVendorOrders(currentUserId).safeState(emptyList(), "vendorOrders")
    val vendorLedger: StateFlow<List<LedgerEntry>> = repo.observeVendorLedger(currentUserId).safeState(emptyList(), "vendorLedger")

    // Driver streams
    val myDriverProfile: StateFlow<DriverProfile?> = repo.observeMyDriverProfile(currentUserId).safeState(null, "myDriver")
    val driverAssignedOrders: StateFlow<List<MarketplaceOrder>> = repo.observeDriverAssignedOrders(currentUserId).safeState(emptyList(), "driverAssigned")
    val availablePlatformOrders: StateFlow<List<MarketplaceOrder>> = repo.observeAvailablePlatformOrders().safeState(emptyList(), "availableOrders")
    val driverLedger: StateFlow<List<LedgerEntry>> = repo.observeDriverLedger(currentUserId).safeState(emptyList(), "driverLedger")
    val approvedDriverPresence: StateFlow<List<DriverPresence>> = repo.observeApprovedDriverPresence().safeState(emptyList(), "driverPresence")

    // Admin streams (ONLY subscribed when isAdmin is true!)
    val allStoresAdmin: StateFlow<List<Store>> =
        (if (isAdmin) repo.observeAllStoresAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminStores")
    val allOrdersAdmin: StateFlow<List<MarketplaceOrder>> =
        (if (isAdmin) repo.observeAllOrdersAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminOrders")
    val allDriversAdmin: StateFlow<List<DriverProfile>> =
        (if (isAdmin) repo.observeAllDriversAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminDrivers")
    val allUsersAdmin: StateFlow<List<UserProfile>> =
        (if (isAdmin) repo.observeAllUsersAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminUsers")
    val allLedgerAdmin: StateFlow<List<LedgerEntry>> =
        (if (isAdmin) repo.observeAllLedgerAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminLedger")
    val allTicketsAdmin: StateFlow<List<SupportTicket>> =
        (if (isAdmin) repo.observeAllTicketsAdmin() else flowOf(emptyList())).safeState(emptyList(), "adminTickets")

    // Local session UI states
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _selectedAddress = MutableStateFlow<SavedAddress?>(null)
    val selectedAddress: StateFlow<SavedAddress?> = _selectedAddress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureUserProfile(preferredLang.value)
        }
    }

    fun clearMessage() { _message.value = null }
    fun showMessage(text: String) { _message.value = text }

    fun toggleLanguage() {
        val next = if (preferredLang.value == "ar") "en" else "ar"
        viewModelScope.launch {
            prefs.setPreferredLang(next)
            repo.updateUserProfile(
                name = userProfile.value?.name.orEmpty().ifBlank { "مستخدم" },
                phone = userProfile.value?.phone.orEmpty(),
                preferredLang = next,
            )
        }
    }

    // === CART ===
    fun addToCart(product: Product, store: Store, qty: Int, option: String, addons: List<String>, note: String) {
        val current = _cart.value
        val existingStoreId = current.firstOrNull()?.store?.id
        if (existingStoreId != null && existingStoreId != store.id) {
            _cart.value = listOf(CartItem(product, store, qty, option, addons, note))
            _appliedCoupon.value = null
            _message.value = if (preferredLang.value == "ar") "تم استبدال السلة بمنتجات من ${store.nameAr}" else "Cart replaced with items from ${store.nameAr}"
            return
        }
        val matchIdx = current.indexOfFirst { it.product.id == product.id && it.selectedOption == option && it.selectedAddons == addons }
        _cart.value = if (matchIdx >= 0) {
            current.toMutableList().also { list ->
                val old = list[matchIdx]
                list[matchIdx] = old.copy(qty = (old.qty + qty).coerceAtLeast(1))
            }
        } else {
            current + CartItem(product, store, qty.coerceAtLeast(1), option, addons, note)
        }
        _message.value = if (preferredLang.value == "ar") "تمت الإضافة للسلة" else "Added to cart"
    }

    fun updateCartQty(index: Int, delta: Int) {
        val list = _cart.value.toMutableList()
        if (index !in list.indices) return
        val newQty = list[index].qty + delta
        if (newQty <= 0) list.removeAt(index) else list[index] = list[index].copy(qty = newQty)
        _cart.value = list
        if (list.isEmpty()) _appliedCoupon.value = null
    }

    fun clearCart() {
        _cart.value = emptyList()
        _appliedCoupon.value = null
    }

    fun applyCouponCode(code: String) {
        val clean = code.trim().uppercase()
        val match = coupons.value.firstOrNull { it.active && it.code.equals(clean, ignoreCase = true) }
        if (match == null) {
            _appliedCoupon.value = null
            _message.value = if (preferredLang.value == "ar") "كود الخصم غير صالح أو غير نشط" else "Invalid or inactive coupon"
        } else {
            _appliedCoupon.value = match
            _message.value = if (preferredLang.value == "ar") "تم تطبيق خصم ${match.discountPercent.toInt()}%" else "Coupon applied (${match.discountPercent.toInt()}%)"
        }
    }

    fun reorderFromOrder(order: MarketplaceOrder) {
        val store = approvedStores.value.firstOrNull { it.id == order.storeId } ?: return
        val matched = order.items.mapNotNull { itemMap ->
            val pid = itemMap["productId"] as? String ?: return@mapNotNull null
            val product = availableProducts.value.firstOrNull { it.id == pid } ?: return@mapNotNull null
            val qty = (itemMap["qty"] as? Number)?.toInt() ?: 1
            CartItem(product = product, store = store, qty = qty.coerceAtLeast(1))
        }
        if (matched.isNotEmpty()) {
            _cart.value = matched
            _message.value = "تمت إعادة إضافة المنتجات إلى السلة"
        } else {
            _message.value = "بعض المنتجات غير متاحة حالياً"
        }
    }

    private fun runMutation(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { if (successMsg != null) _message.value = successMsg }
                .onFailure { _message.value = it.message ?: "حدث خطأ غير متوقع" }
        }
    }

    // === CUSTOMER ===
    fun placeCurrentOrder(notes: String, phoneOverride: String, addressOverride: String, lat: Double, lng: Double, onDone: () -> Unit) {
        val items = _cart.value
        if (items.isEmpty()) return
        val store = items.first().store
        val profile = userProfile.value
        val addr = addressOverride.ifBlank { _selectedAddress.value?.details ?: profile?.parsedAddresses()?.firstOrNull()?.details.orEmpty() }
        val zoneId = _selectedAddress.value?.zoneId ?: store.zoneId
        val zone = zones.value.firstOrNull { it.id == zoneId }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.placeOrder(
                store = store,
                items = items,
                customerName = profile?.name.orEmpty().ifBlank { "عميل واصل" },
                customerPhone = phoneOverride.ifBlank { profile?.phone.orEmpty() },
                deliveryAddress = addr.ifBlank { "عنوان العميل" },
                customerLat = if (lat != 0.0) lat else (_selectedAddress.value?.lat ?: 0.0),
                customerLng = if (lng != 0.0) lng else (_selectedAddress.value?.lng ?: 0.0),
                coupon = _appliedCoupon.value,
                notes = notes,
                config = appConfig.value,
                zone = zone,
            )
            _isBusy.value = false
            res.onSuccess {
                clearCart()
                _message.value = "تم إرسال طلبك بنجاح!"
                onDone()
            }.onFailure {
                _message.value = it.message ?: "تعذر إرسال الطلب"
            }
        }
    }

    fun selectAddress(addr: SavedAddress) { _selectedAddress.value = addr }
    fun updateProfile(name: String, phone: String) = runMutation("تم تحديث الملف الشخصي") {
        repo.updateUserProfile(name, phone, preferredLang.value)
    }
    fun saveAddress(addr: SavedAddress) = runMutation("تم حفظ العنوان") {
        val list = (userProfile.value?.parsedAddresses().orEmpty() + addr).take(10)
        repo.saveAddresses(list)
    }
    fun toggleFavoriteStore(storeId: String) = runMutation {
        repo.toggleFavoriteStore(userProfile.value?.favoriteStoreIds.orEmpty(), storeId)
    }
    fun toggleFavoriteProduct(productId: String) = runMutation {
        repo.toggleFavoriteProduct(userProfile.value?.favoriteProductIds.orEmpty(), productId)
    }
    fun submitReview(orderId: String, targetType: ReviewTarget, targetId: String, rating: Int, comment: String) =
        runMutation("شكراً لتقييمك!") {
            repo.submitReview(userProfile.value?.name.orEmpty(), orderId, targetType, targetId, rating, comment)
        }
    fun createTicket(orderId: String, subject: String, msg: String) =
        runMutation("تم إرسال الشكوى للدعم") {
            repo.createTicket(userProfile.value?.name.orEmpty(), orderId, subject, msg)
        }
    fun markNotificationRead(id: String) = runMutation { repo.markNotificationRead(id) }

    // === ORDERS ===
    fun updateOrderStatus(order: MarketplaceOrder, newStatus: OrderStatus, reason: String = "", collected: Boolean = false) =
        runMutation("تم تحديث حالة الطلب") {
            repo.updateOrderStatus(order, newStatus, reason, collected)
        }

    // === VENDOR ===
    fun registerStore(store: Store) = runMutation("تم إرسال طلب تسجيل المتجر — بانتظار موافقة الإدارة") {
        repo.registerStore(store)
    }
    fun toggleStoreOpen(storeId: String, openNow: Boolean) = runMutation {
        repo.toggleStoreOpen(storeId, openNow)
    }
    fun updateStoreLogoOrCover(storeId: String, logoUrl: String? = null, coverUrl: String? = null) {
        val map = buildMap<String, Any> {
            if (!logoUrl.isNullOrBlank()) put("logoUrl", logoUrl)
            if (!coverUrl.isNullOrBlank()) put("coverUrl", coverUrl)
        }
        if (map.isNotEmpty()) runMutation("تم تحديث صور المتجر") { repo.updateStoreDetails(storeId, map) }
    }
    fun saveProduct(product: Product) = runMutation("تم حفظ المنتج") { repo.saveProduct(product) }
    fun deleteProduct(productId: String) = runMutation("تم حذف المنتج") { repo.deleteProduct(productId) }

    // === DRIVER ===
    fun registerDriver(
        name: String, phone: String, address: String, vehicleType: String,
        vehiclePlate: String, payoutAccount: String, zoneId: String, docUrl: String,
    ) = runMutation("تم إرسال طلب انضمام المندوب — بانتظار موافقة الإدارة") {
        repo.registerDriver(name, phone, address, vehicleType, vehiclePlate, payoutAccount, zoneId, docUrl)
    }
    fun setDriverAvailability(availability: DriverAvailability, lat: Double? = null, lng: Double? = null) =
        runMutation("تم تحديث حالة العمل") { repo.updateDriverAvailability(availability, lat, lng) }
    fun claimOrder(orderId: String) = runMutation("تم قبول الطلب!") { repo.claimOrderAsDriver(orderId) }
    fun declineOrder(order: MarketplaceOrder, reason: String) =
        runMutation("تم رفض الطلب وإعادته للتوزيع") { repo.declineAssignedOrder(order, reason) }

    // === ADMIN ===
    fun adminSaveConfig(config: AppConfig) = runMutation("تم حفظ إعدادات الهوية والتطبيق") { repo.adminSaveAppConfig(config) }
    fun adminSeedCategories() = runMutation("تم إضافة الـ 21 قسماً الافتراضية") { repo.adminSeedDefaultCategories() }
    fun adminSaveCategory(id: String, nameAr: String, nameEn: String, iconKey: String, sortOrder: Long, active: Boolean) =
        runMutation("تم حفظ القسم") { repo.adminSaveCategory(id, nameAr, nameEn, iconKey, sortOrder, active) }
    fun adminUpdateStore(storeId: String, status: StoreStatus, featured: Boolean, deliveryType: DeliveryType) =
        runMutation("تم تحديث المتجر") { repo.adminUpdateStoreStatus(storeId, status, featured, deliveryType) }
    fun adminUpdateDriver(driverId: String, status: ApprovalStatus) =
        runMutation("تم تحديث حالة المندوب") { repo.adminUpdateDriverApproval(driverId, status) }
    fun adminSettleDriver(driver: DriverProfile) =
        runMutation("تم تسجيل تسوية المندوب في السجل المالي") { repo.adminSettleDriverBalance(driver) }
    fun adminAssignDriver(orderId: String, driverId: String) =
        runMutation("تم تحديث تعيين المندوب") { repo.adminAssignDriver(orderId, driverId) }
    fun adminSaveCoupon(code: String, pct: Double, maxDiscount: Double, minOrder: Double, active: Boolean) =
        runMutation("تم حفظ الكوبون") { repo.adminSaveCoupon(code, pct, maxDiscount, minOrder, active) }
    fun adminSaveZone(nameAr: String, city: String, fee: Double, payout: Double, etaMin: Long) =
        runMutation("تم إضافة منطقة التوصيل") { repo.adminSaveZone(nameAr, city, fee, payout, etaMin) }
    fun adminReplyTicket(ticketId: String, status: TicketStatus, reply: String) =
        runMutation("تم إرسال الرد") { repo.adminReplyTicket(ticketId, status, reply) }
    fun adminSettleLedgerEntry(entryId: String) =
        runMutation("تمت تسوية القيد المالي") { repo.adminMarkLedgerSettled(entryId) }
}
