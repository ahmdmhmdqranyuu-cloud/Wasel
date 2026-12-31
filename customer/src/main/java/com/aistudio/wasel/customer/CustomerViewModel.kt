package com.aistudio.wasel.customer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.wasel.core.model.CategoryDto
import com.aistudio.wasel.core.model.CreateOrderRequest
import com.aistudio.wasel.core.model.LoginRequest
import com.aistudio.wasel.core.model.NotificationDto
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.OrderItemRequest
import com.aistudio.wasel.core.model.OrderTrackingResponse
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.model.ReasonRequest
import com.aistudio.wasel.core.model.RegisterRequest
import com.aistudio.wasel.core.model.ReviewRequest
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.model.UserDto
import com.aistudio.wasel.core.network.ApiNotConfiguredException
import com.aistudio.wasel.core.network.WaselApiClient
import com.aistudio.wasel.core.firebase.FirestoreSyncRepository
import com.aistudio.wasel.core.storage.TokenStore
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartEntry(val product: ProductDto, val qty: Int)

data class CustomerUiState(
    val isConfigured: Boolean = WaselApiClient.isConfigured(BuildConfig.API_BASE_URL),
    val connectionState: BackendConnectionState = if (WaselApiClient.isConfigured(BuildConfig.API_BASE_URL)) {
        BackendConnectionState.CHECKING
    } else BackendConnectionState.NOT_CONFIGURED,
    val sessionReady: Boolean = false,
    val user: UserDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val categories: List<CategoryDto> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val stores: List<StoreDto> = emptyList(),
    val activeStore: StoreDto? = null,
    val storeProducts: List<ProductDto> = emptyList(),
    val cartStore: StoreDto? = null,
    val cart: Map<String, CartEntry> = emptyMap(),
    val orders: List<OrderDto> = emptyList(),
    val tracking: OrderTrackingResponse? = null,
    val isFirestoreLive: Boolean = false,
    val lastTrackingUpdatedMs: Long = 0L,
    val notifications: List<NotificationDto> = emptyList(),
)

class CustomerViewModel(app: Application) : AndroidViewModel(app) {
    private val tokenStore = TokenStore(app)
    private val api = WaselApiClient.create(BuildConfig.API_BASE_URL, tokenStore)
    private val firestoreSync = FirestoreSyncRepository(app)
    private var trackingJob: Job? = null

    private val _state = MutableStateFlow(CustomerUiState())
    val state: StateFlow<CustomerUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = tokenStore.sessionFlow.first()
            if (saved != null && saved.user.role == "CUSTOMER") {
                tokenStore.currentToken()
                _state.update { it.copy(user = saved.user, sessionReady = true) }
                refreshAll()
            } else {
                _state.update { it.copy(sessionReady = true) }
            }
        }
    }

    private fun requireApi() = api ?: throw ApiNotConfiguredException()

    fun clearMessages() {
        _state.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val res = requireApi().login(LoginRequest(email, password))
                if (res.user.role != "CUSTOMER") {
                    throw IllegalStateException("هذا الحساب ليس حساب عميل. استخدم التطبيق المخصص لدورك.")
                }
                tokenStore.saveSession(res.token, res.user)
                res.user
            }.onSuccess { user ->
                _state.update { it.copy(user = user, isLoading = false) }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun register(name: String, email: String, phone: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val res = requireApi().register(
                    RegisterRequest(name = name, email = email, phone = phone, password = password, role = "CUSTOMER"),
                )
                tokenStore.saveSession(res.token, res.user)
                res.user
            }.onSuccess { user ->
                _state.update { it.copy(user = user, isLoading = false) }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            tokenStore.clear()
            _state.value = CustomerUiState(sessionReady = true)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val service = requireApi()
                service.health()
                val me = runCatching { service.getMe().user }.getOrNull()
                val cats = service.getCategories().categories
                val st = service.getStores(
                    categoryId = _state.value.selectedCategoryId,
                    q = _state.value.searchQuery.ifBlank { null },
                ).stores
                val orders = service.getMyOrders().orders
                val notifs = service.getNotifications().notifications
                Triple(me to cats, st, orders to notifs)
            }.onSuccess { (meCats, stores, pair) ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        connectionState = BackendConnectionState.CONFIGURED_ONLINE,
                        user = meCats.first ?: it.user,
                        categories = meCats.second,
                        stores = stores,
                        orders = pair.first,
                        notifications = pair.second,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        connectionState = if (it.isConfigured) BackendConnectionState.OFFLINE else BackendConnectionState.NOT_CONFIGURED,
                        errorMessage = WaselApiClient.extractErrorMessage(err),
                    )
                }
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            runCatching { requireApi().markNotificationRead(notificationId) }
                .onSuccess {
                    _state.update { cur ->
                        cur.copy(notifications = cur.notifications.map { if (it.id == notificationId) it.copy(readFlag = 1) else it })
                    }
                }
        }
    }

    fun filterStores(categoryId: String?, query: String) {
        _state.update { it.copy(selectedCategoryId = categoryId, searchQuery = query) }
        viewModelScope.launch {
            runCatching {
                requireApi().getStores(
                    categoryId = categoryId,
                    q = query.trim().ifBlank { null },
                ).stores
            }.onSuccess { list ->
                _state.update { it.copy(stores = list) }
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun openStore(store: StoreDto) {
        _state.update { it.copy(activeStore = store, storeProducts = emptyList(), isLoading = true) }
        viewModelScope.launch {
            runCatching { requireApi().getStoreProducts(store.id).products }
                .onSuccess { list -> _state.update { it.copy(storeProducts = list, isLoading = false) } }
                .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun closeStore() {
        _state.update { it.copy(activeStore = null, storeProducts = emptyList()) }
    }

    fun addToCart(store: StoreDto, product: ProductDto) {
        val currentStore = _state.value.cartStore
        val resetCart = currentStore != null && currentStore.id != store.id
        val base = if (resetCart) emptyMap() else _state.value.cart
        val existing = base[product.id]
        val nextQty = ((existing?.qty ?: 0) + 1).coerceAtMost(50)
        _state.update {
            it.copy(
                cartStore = store,
                cart = base + (product.id to CartEntry(product, nextQty)),
                infoMessage = if (resetCart) "تم تحديث السلة لمنتجات ${store.nameAr}" else "تمت إضافة ${product.nameAr} للسلة",
            )
        }
    }

    fun changeCartQty(productId: String, delta: Int) {
        val cur = _state.value.cart[productId] ?: return
        val next = cur.qty + delta
        val updated = if (next <= 0) {
            _state.value.cart - productId
        } else {
            _state.value.cart + (productId to cur.copy(qty = next.coerceAtMost(50)))
        }
        _state.update {
            it.copy(
                cart = updated,
                cartStore = if (updated.isEmpty()) null else it.cartStore,
            )
        }
    }

    fun clearCart() {
        _state.update { it.copy(cart = emptyMap(), cartStore = null, infoMessage = "تم تفريغ السلة.") }
    }

    fun placeOrder(
        address: String,
        phone: String,
        couponCode: String,
        notes: String,
        lat: Double,
        lng: Double,
        onCreated: () -> Unit,
    ) {
        val store = _state.value.cartStore ?: return
        val entries = _state.value.cart.values.toList()
        if (entries.isEmpty() || address.isBlank()) {
            _state.update { it.copy(errorMessage = "أدخل عنوان التوصيل وأضف منتجاً واحداً على الأقل.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                requireApi().createOrder(
                    CreateOrderRequest(
                        storeId = store.id,
                        items = entries.map { OrderItemRequest(it.product.id, it.qty) },
                        deliveryAddress = address.trim(),
                        customerPhone = phone.trim(),
                        customerLat = lat,
                        customerLng = lng,
                        couponCode = couponCode.trim().ifBlank { null },
                        notes = notes.trim(),
                    ),
                )
            }.onSuccess { resp ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        cart = emptyMap(),
                        cartStore = null,
                        infoMessage = "تم إرسال الطلب #${resp.order.id} بنجاح",
                    )
                }
                refreshAll()
                onCreated()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun loadTracking(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().getOrderTracking(orderId) }
                .onSuccess { resp ->
                    _state.update {
                        it.copy(
                            tracking = resp,
                            lastTrackingUpdatedMs = System.currentTimeMillis(),
                            connectionState = BackendConnectionState.CONFIGURED_ONLINE,
                        )
                    }
                    startFirestoreTrackingIfAvailable(orderId)
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            connectionState = if (it.isConfigured) BackendConnectionState.OFFLINE else BackendConnectionState.NOT_CONFIGURED,
                            errorMessage = WaselApiClient.extractErrorMessage(err),
                        )
                    }
                }
        }
    }

    private fun startFirestoreTrackingIfAvailable(orderId: String) {
        if (!firestoreSync.isAvailable()) {
            _state.update { it.copy(isFirestoreLive = false) }
            return
        }
        if (trackingJob?.isActive == true) return
        _state.update { it.copy(isFirestoreLive = true) }
        trackingJob = viewModelScope.launch {
            firestoreSync.observeOrderTracking(orderId).collectLatest { snap ->
                if (snap == null || snap.orderId != orderId) return@collectLatest
                _state.update { cur ->
                    val existing = cur.tracking ?: return@update cur
                    if (existing.order.id != orderId) return@update cur
                    val mergedOrder = existing.order.copy(
                        status = snap.status.ifBlank { existing.order.status },
                        driverId = snap.driverId.ifBlank { existing.order.driverId },
                        driverLat = if (snap.driverLat != 0.0) snap.driverLat else existing.order.driverLat,
                        driverLng = if (snap.driverLng != 0.0) snap.driverLng else existing.order.driverLng,
                    )
                    cur.copy(
                        tracking = existing.copy(order = mergedOrder),
                        lastTrackingUpdatedMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    fun closeTracking() {
        trackingJob?.cancel()
        trackingJob = null
        _state.update { it.copy(tracking = null, isFirestoreLive = false) }
    }

    override fun onCleared() {
        trackingJob?.cancel()
        super.onCleared()
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { requireApi().cancelOrder(orderId, ReasonRequest("ألغى العميل الطلب")) }
                .onSuccess {
                    _state.update { it.copy(isLoading = false, tracking = null, infoMessage = "تم إلغاء الطلب") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun submitReview(orderId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { requireApi().reviewOrder(orderId, ReviewRequest(rating = rating, comment = comment)) }
                .onSuccess {
                    _state.update { it.copy(isLoading = false, infoMessage = "شكراً لتقييمك!") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }
}
