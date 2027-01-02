package com.aistudio.wasel.merchant

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.wasel.core.model.AcceptOrderRequest
import com.aistudio.wasel.core.model.CreateProductRequest
import com.aistudio.wasel.core.model.CreateStoreRequest
import com.aistudio.wasel.core.model.LoginRequest
import com.aistudio.wasel.core.model.MerchantReportDto
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.ProductDto
import com.aistudio.wasel.core.model.ReasonRequest
import com.aistudio.wasel.core.model.RegisterRequest
import com.aistudio.wasel.core.model.StoreDto
import com.aistudio.wasel.core.model.UpdateProductRequest
import com.aistudio.wasel.core.model.UpdateStoreRequest
import com.aistudio.wasel.core.model.UserDto
import com.aistudio.wasel.core.network.ApiNotConfiguredException
import com.aistudio.wasel.core.network.WaselApiClient
import com.aistudio.wasel.core.storage.TokenStore
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

data class MerchantUiState(
    val isConfigured: Boolean = WaselApiClient.isConfigured(BuildConfig.API_BASE_URL),
    val connectionState: BackendConnectionState = if (WaselApiClient.isConfigured(BuildConfig.API_BASE_URL)) {
        BackendConnectionState.CHECKING
    } else BackendConnectionState.NOT_CONFIGURED,
    val sessionReady: Boolean = false,
    val user: UserDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val stores: List<StoreDto> = emptyList(),
    val selectedStore: StoreDto? = null,
    val products: List<ProductDto> = emptyList(),
    val orders: List<OrderDto> = emptyList(),
    val report: MerchantReportDto = MerchantReportDto(),
    val lastUploadedImageUrl: String = "",
)

class MerchantViewModel(app: Application) : AndroidViewModel(app) {
    private val tokenStore = TokenStore(app)
    private val api = WaselApiClient.create(BuildConfig.API_BASE_URL, tokenStore)

    private val _state = MutableStateFlow(MerchantUiState())
    val state: StateFlow<MerchantUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = tokenStore.sessionFlow.first()
            if (saved != null && saved.user.role == "MERCHANT") {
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

    fun clearUploadedImage() {
        _state.update { it.copy(lastUploadedImageUrl = "") }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val res = requireApi().login(LoginRequest(email, password))
                if (res.user.role != "MERCHANT" && res.user.role != "ADMIN") {
                    throw IllegalStateException("هذا الحساب ليس حساب تاجر.")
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
                    RegisterRequest(name = name, email = email, phone = phone, password = password, role = "MERCHANT"),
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
            _state.value = MerchantUiState(sessionReady = true)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val service = requireApi()
                service.health()
                val me = runCatching { service.getMe().user }.getOrNull()
                val stores = service.getMerchantStores().stores
                val activeStore = stores.firstOrNull { it.id == _state.value.selectedStore?.id } ?: stores.firstOrNull()
                val products = if (activeStore != null) service.getMerchantProducts(activeStore.id).products else emptyList()
                val orders = service.getMerchantOrders().orders
                val report = service.getMerchantReports().report
                listOf(stores, activeStore, products, orders, report, me)
            }.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                _state.update {
                    it.copy(
                        isLoading = false,
                        connectionState = BackendConnectionState.CONFIGURED_ONLINE,
                        user = (data[5] as UserDto?) ?: it.user,
                        stores = data[0] as List<StoreDto>,
                        selectedStore = data[1] as StoreDto?,
                        products = data[2] as List<ProductDto>,
                        orders = data[3] as List<OrderDto>,
                        report = data[4] as MerchantReportDto,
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

    fun createStore(nameAr: String, address: String, phone: String, openHours: String, categoryId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                requireApi().createStore(
                    CreateStoreRequest(
                        nameAr = nameAr,
                        address = address,
                        phone = phone,
                        openHours = openHours.ifBlank { "09:00 - 23:00" },
                        categoryId = categoryId.ifBlank { "restaurants" },
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(isLoading = false, infoMessage = "تم إرسال بيانات المتجر للمراجعة من الإدارة.") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun selectStore(store: StoreDto) {
        _state.update { it.copy(selectedStore = store) }
        viewModelScope.launch {
            runCatching {
                requireApi().getMerchantProducts(store.id).products
            }.onSuccess { prods ->
                _state.update { it.copy(products = prods) }
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun updateStoreStatus(storeId: String, openNow: Boolean, openHours: String) {
        viewModelScope.launch {
            runCatching {
                requireApi().updateStore(storeId, UpdateStoreRequest(openNow = openNow, openHours = openHours))
            }.onSuccess {
                _state.update { it.copy(infoMessage = "تم تحديث حالة وساعات عمل المتجر.") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun updateStoreProfile(
        storeId: String,
        nameAr: String,
        descriptionAr: String,
        phone: String,
        openHours: String,
        openNow: Boolean,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                requireApi().updateStore(
                    storeId,
                    UpdateStoreRequest(
                        nameAr = nameAr.trim().ifBlank { null },
                        descriptionAr = descriptionAr.trim(),
                        phone = phone.trim().ifBlank { null },
                        openHours = openHours.trim().ifBlank { null },
                        openNow = openNow,
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(isLoading = false, infoMessage = "تم تحديث بيانات المتجر بنجاح.") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun uploadProductImage(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val part = withContext(Dispatchers.IO) {
                    val cr = getApplication<Application>().contentResolver
                    val mime = cr.getType(uri) ?: "image/jpeg"
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("تعذر قراءة الصورة المختارة.")
                    if (bytes.size > 5 * 1024 * 1024) {
                        throw IllegalStateException("الحد الأقصى لحجم الصورة 5 ميجابايت.")
                    }
                    val reqBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("file", "product.jpg", reqBody)
                }
                requireApi().uploadImage(part)
            }.onSuccess { resp ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        lastUploadedImageUrl = resp.url,
                        infoMessage = "تم رفع الصورة بنجاح عبر السيرفر.",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun addProduct(
        nameAr: String,
        price: Double,
        originalPrice: Double = 0.0,
        stock: Int,
        description: String,
        imageUrl: String,
    ) {
        val storeId = _state.value.selectedStore?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                requireApi().createProduct(
                    storeId,
                    CreateProductRequest(
                        nameAr = nameAr,
                        descriptionAr = description,
                        price = price,
                        originalPrice = originalPrice.coerceAtLeast(0.0),
                        stock = stock,
                        imageUrl = imageUrl,
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(isLoading = false, lastUploadedImageUrl = "", infoMessage = "تمت إضافة المنتج.") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun toggleProductAvailability(product: ProductDto) {
        viewModelScope.launch {
            runCatching {
                requireApi().updateProduct(product.id, UpdateProductRequest(available = !product.isAvailable))
            }.onSuccess { refreshAll() }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun updateProductPrice(productId: String, newPrice: Double) {
        viewModelScope.launch {
            runCatching {
                requireApi().updateProduct(productId, UpdateProductRequest(price = newPrice))
            }.onSuccess {
                _state.update { it.copy(infoMessage = "تم تحديث السعر.") }
                refreshAll()
            }.onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun adjustProductStock(product: ProductDto, delta: Int) {
        val nextStock = (product.stock + delta).coerceAtLeast(0)
        viewModelScope.launch {
            runCatching {
                requireApi().updateProduct(
                    product.id,
                    UpdateProductRequest(
                        stock = nextStock,
                        available = if (nextStock == 0) false else product.isAvailable,
                    ),
                )
            }.onSuccess {
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun updateProduct(
        productId: String,
        nameAr: String,
        price: Double,
        originalPrice: Double,
        stock: Int,
        imageUrl: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                requireApi().updateProduct(
                    productId,
                    UpdateProductRequest(
                        nameAr = nameAr.trim().ifBlank { null },
                        price = price,
                        originalPrice = originalPrice.coerceAtLeast(0.0),
                        stock = stock.coerceAtLeast(0),
                        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(lastUploadedImageUrl = "", infoMessage = "تم تحديث بيانات المنتج والمخزون.") }
                refreshAll()
            }.onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            runCatching { requireApi().deleteProduct(productId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم حذف المنتج.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun acceptOrder(orderId: String, prepMinutes: Int) {
        viewModelScope.launch {
            runCatching { requireApi().acceptOrder(orderId, AcceptOrderRequest(prepMinutes)) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم قبول الطلب وتحديد وقت التجهيز: $prepMinutes دقيقة.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun rejectOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            runCatching { requireApi().rejectOrder(orderId, ReasonRequest(reason.ifBlank { "اعتذر المتجر" })) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم رفض الطلب.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun prepareOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().prepareOrder(orderId) }
                .onSuccess { refreshAll() }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun markOrderReady(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().markOrderReady(orderId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم تحويل الطلب إلى انتظار المندوب.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }
}
