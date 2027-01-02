package com.aistudio.wasel.driver

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.wasel.core.firebase.FirebaseAuthManager
import com.aistudio.wasel.core.firebase.FirestoreSyncRepository
import com.aistudio.wasel.core.model.AvailabilityRequest
import com.aistudio.wasel.core.model.CreatePayoutRequest
import com.aistudio.wasel.core.model.DriverEarningsResponse
import com.aistudio.wasel.core.model.DriverPayoutDto
import com.aistudio.wasel.core.model.DriverProfileDto
import com.aistudio.wasel.core.model.LocationUpdateRequest
import com.aistudio.wasel.core.model.LoginRequest
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.RegisterRequest
import com.aistudio.wasel.core.model.UserDto
import com.aistudio.wasel.core.network.ApiNotConfiguredException
import com.aistudio.wasel.core.network.WaselApiClient
import com.aistudio.wasel.core.storage.TokenStore
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DriverUiState(
    val isConfigured: Boolean = WaselApiClient.isConfigured(BuildConfig.API_BASE_URL),
    val connectionState: BackendConnectionState = if (WaselApiClient.isConfigured(BuildConfig.API_BASE_URL)) {
        BackendConnectionState.CHECKING
    } else BackendConnectionState.NOT_CONFIGURED,
    val sessionReady: Boolean = false,
    val user: UserDto? = null,
    val profile: DriverProfileDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val availableOrders: List<OrderDto> = emptyList(),
    val assignedOrders: List<OrderDto> = emptyList(),
    val earnings: DriverEarningsResponse = DriverEarningsResponse(),
    val payouts: List<DriverPayoutDto> = emptyList(),
    val arrivedOrderIds: Set<String> = emptySet(),
)

class DriverViewModel(app: Application) : AndroidViewModel(app) {
    private val tokenStore = TokenStore(app)
    private val api = WaselApiClient.create(BuildConfig.API_BASE_URL, tokenStore)
    private val firebaseAuth = FirebaseAuthManager(app)
    private val firestoreSync = FirestoreSyncRepository(app, firebaseAuth)

    private val _state = MutableStateFlow(DriverUiState())
    val state: StateFlow<DriverUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = tokenStore.sessionFlow.first()
            if (saved != null && saved.user.role == "DRIVER") {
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
                if (res.user.role != "DRIVER") {
                    throw IllegalStateException("هذا الحساب ليس حساب مندوب توصيل.")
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

    fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        vehicleType: String?,
        vehiclePlate: String?,
        payoutAccount: String?,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val res = requireApi().register(
                    RegisterRequest(
                        name = name,
                        email = email,
                        phone = phone,
                        password = password,
                        role = "DRIVER",
                        vehicleType = vehicleType?.ifBlank { "MOTORCYCLE" },
                        vehiclePlate = vehiclePlate,
                        payoutAccount = payoutAccount,
                    ),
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
            _state.value = DriverUiState(sessionReady = true)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val service = requireApi()
                service.health()
                val me = runCatching { service.getMe().user }.getOrNull()
                val profile = service.getDriverProfile().driver
                val avail = service.getAvailableDriverOrders().orders
                val assigned = service.getAssignedDriverOrders().orders
                val earn = service.getDriverEarnings()
                val payouts = runCatching { service.getDriverPayouts().payouts }.getOrDefault(emptyList())
                listOf(profile, avail, assigned, earn, me, payouts)
            }.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                _state.update {
                    it.copy(
                        isLoading = false,
                        connectionState = BackendConnectionState.CONFIGURED_ONLINE,
                        user = (data[4] as UserDto?) ?: it.user,
                        profile = data[0] as DriverProfileDto?,
                        availableOrders = data[1] as List<OrderDto>,
                        assignedOrders = data[2] as List<OrderDto>,
                        earnings = data[3] as DriverEarningsResponse,
                        payouts = data[5] as List<DriverPayoutDto>,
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

    fun toggleAvailability(available: Boolean) {
        viewModelScope.launch {
            val status = if (available) "AVAILABLE" else "OFFLINE"
            runCatching { requireApi().updateDriverAvailability(AvailabilityRequest(status)) }
                .onSuccess {
                    if (firestoreSync.isAvailable() && firebaseAuth.currentUserId() != null) {
                        val p = _state.value.profile
                        firestoreSync.syncDriverPresence(p?.lastLat ?: 0.0, p?.lastLng ?: 0.0, status)
                    }
                    _state.update { it.copy(infoMessage = if (available) "أنت الآن متاح لاستقبال الطلبات." else "أنت الآن غير متصل.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun pushLocation(lat: Double, lng: Double, orderId: String? = null) {
        viewModelScope.launch {
            runCatching { requireApi().updateDriverLocation(LocationUpdateRequest(lat, lng, orderId)) }
                .onSuccess {
                    if (firestoreSync.isAvailable() && firebaseAuth.currentUserId() != null) {
                        val avail = _state.value.profile?.availabilityStatus ?: "AVAILABLE"
                        firestoreSync.syncDriverPresence(lat, lng, avail)
                        if (!orderId.isNullOrBlank()) {
                            firestoreSync.syncOrderDriverLocation(orderId, lat, lng)
                        }
                    }
                    _state.update { it.copy(infoMessage = "تم تحديث موقعك الحي على السيرفر.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun claimOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().claimOrder(orderId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم قبول مهمة التوصيل #$orderId") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun pickupOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().pickupOrder(orderId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم تأكيد الاستلام من المتجر.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun markOnTheWay(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().markOnTheWay(orderId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "أنت الآن في الطريق للعميل.") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun markArrivedAtStore(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().arrivedAtStore(orderId) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            arrivedOrderIds = it.arrivedOrderIds + orderId,
                            infoMessage = "تم إبلاغ المتجر والعميل بوصولك للمتجر.",
                        )
                    }
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }

    fun requestPayout(amount: Double, payoutAccount: String, note: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                requireApi().requestDriverPayout(
                    CreatePayoutRequest(
                        amount = amount,
                        payoutAccount = payoutAccount.trim().ifBlank { null },
                        note = note.trim(),
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(infoMessage = "تم إرسال طلب سحب الأرباح بنجاح للمراجعة.") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun deliverOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { requireApi().deliverOrder(orderId) }
                .onSuccess {
                    _state.update { it.copy(infoMessage = "تم تأكيد التسليم وإضافة أرباحك للحساب!") }
                    refreshAll()
                }
                .onFailure { err -> _state.update { it.copy(errorMessage = WaselApiClient.extractErrorMessage(err)) } }
        }
    }
}
