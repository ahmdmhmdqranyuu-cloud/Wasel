package com.aistudio.wasel.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.wasel.core.firebase.FirebaseAuthManager
import com.aistudio.wasel.core.firebase.FirestoreSyncRepository
import com.aistudio.wasel.core.model.AdminDriverDto
import com.aistudio.wasel.core.model.AdminLedgerEntryDto
import com.aistudio.wasel.core.model.AdminOverviewResponse
import com.aistudio.wasel.core.model.AdminStoreDto
import com.aistudio.wasel.core.model.AdminUserDto
import com.aistudio.wasel.core.model.AppSettingsDto
import com.aistudio.wasel.core.model.CouponDto
import com.aistudio.wasel.core.model.CreateCouponRequest
import com.aistudio.wasel.core.model.CreateZoneRequest
import com.aistudio.wasel.core.model.DriverPayoutDto
import com.aistudio.wasel.core.model.LoginRequest
import com.aistudio.wasel.core.model.OrderDto
import com.aistudio.wasel.core.model.UpdateAdminDriverRequest
import com.aistudio.wasel.core.model.UpdateAdminPayoutRequest
import com.aistudio.wasel.core.model.UpdateAdminStoreRequest
import com.aistudio.wasel.core.model.UpdateAdminUserRequest
import com.aistudio.wasel.core.model.UpdateSettingsRequest
import com.aistudio.wasel.core.model.UserDto
import com.aistudio.wasel.core.model.ZoneDto
import com.aistudio.wasel.core.network.ApiNotConfiguredException
import com.aistudio.wasel.core.network.WaselApiClient
import com.aistudio.wasel.core.storage.TokenStore
import com.aistudio.wasel.core.ui.components.BackendConnectionState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val isConfigured: Boolean = WaselApiClient.isConfigured(BuildConfig.API_BASE_URL),
    val connectionState: BackendConnectionState = if (WaselApiClient.isConfigured(BuildConfig.API_BASE_URL)) {
        BackendConnectionState.CHECKING
    } else BackendConnectionState.NOT_CONFIGURED,
    val sessionReady: Boolean = false,
    val user: UserDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val overview: AdminOverviewResponse = AdminOverviewResponse(),
    val stores: List<AdminStoreDto> = emptyList(),
    val drivers: List<AdminDriverDto> = emptyList(),
    val users: List<AdminUserDto> = emptyList(),
    val orders: List<OrderDto> = emptyList(),
    val ledger: List<AdminLedgerEntryDto> = emptyList(),
    val payouts: List<DriverPayoutDto> = emptyList(),
    val coupons: List<CouponDto> = emptyList(),
    val zones: List<ZoneDto> = emptyList(),
    val settings: AppSettingsDto = AppSettingsDto(),
)

class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val tokenStore = TokenStore(app)
    private val api = WaselApiClient.create(BuildConfig.API_BASE_URL, tokenStore)
    private val firebaseAuth = FirebaseAuthManager(app)
    private val firestoreSync = FirestoreSyncRepository(app, firebaseAuth)

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = tokenStore.sessionFlow.first()
            if (saved != null && saved.user.role == "ADMIN") {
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
                val res = requireApi().login(LoginRequest(email.trim(), password))
                if (res.user.role != "ADMIN") {
                    throw IllegalStateException("هذا الحساب لا يمتلك صلاحيات الإدارة.")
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

    fun logout() {
        viewModelScope.launch {
            tokenStore.clear()
            firebaseAuth.signOut()
            _state.value = AdminUiState(sessionReady = true)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val svc = requireApi()
                svc.health()
                val overviewDef = async { svc.getAdminOverview() }
                val storesDef = async { svc.getAdminStores().stores }
                val driversDef = async { svc.getAdminDrivers().drivers }
                val usersDef = async { svc.getAdminUsers().users }
                val ordersDef = async { svc.getAdminOrders().orders }
                val ledgerDef = async { svc.getAdminLedger().entries }
                val payoutsDef = async { runCatching { svc.getAdminPayouts().payouts }.getOrDefault(emptyList()) }
                val couponsDef = async { svc.getAdminCoupons().coupons }
                val zonesDef = async { svc.getZones().zones }
                val settingsDef = async { svc.getSettings().settings }
                AdminSnapshot(
                    overview = overviewDef.await(),
                    stores = storesDef.await(),
                    drivers = driversDef.await(),
                    users = usersDef.await(),
                    orders = ordersDef.await(),
                    ledger = ledgerDef.await(),
                    payouts = payoutsDef.await(),
                    coupons = couponsDef.await(),
                    zones = zonesDef.await(),
                    settings = settingsDef.await(),
                )
            }.onSuccess { snap ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        connectionState = BackendConnectionState.CONFIGURED_ONLINE,
                        overview = snap.overview,
                        stores = snap.stores,
                        drivers = snap.drivers,
                        users = snap.users,
                        orders = snap.orders,
                        ledger = snap.ledger,
                        payouts = snap.payouts,
                        coupons = snap.coupons,
                        zones = snap.zones,
                        settings = snap.settings,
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

    fun updateStoreStatus(storeId: String, status: String) {
        runAction("تم تحديث حالة المتجر.") {
            requireApi().updateAdminStore(storeId, UpdateAdminStoreRequest(status = status))
        }
    }

    fun toggleStoreFeatured(storeId: String, featured: Boolean) {
        runAction(if (featured) "تم تمييز المتجر في الرئيسية." else "تم إلغاء تمييز المتجر.") {
            requireApi().updateAdminStore(storeId, UpdateAdminStoreRequest(featured = featured))
        }
    }

    fun updateStoreCommission(storeId: String, commissionPercent: Double) {
        runAction("تم تحديث نسبة عمولة المتجر.") {
            requireApi().updateAdminStore(storeId, UpdateAdminStoreRequest(commissionPercent = commissionPercent))
        }
    }

    fun updateDriverStatus(driverId: String, approvalStatus: String) {
        runAction("تم تحديث حالة اعتماد السائق.") {
            requireApi().updateAdminDriver(driverId, UpdateAdminDriverRequest(approvalStatus = approvalStatus))
        }
    }

    fun toggleUserSuspended(userId: String, suspended: Boolean) {
        runAction(if (suspended) "تم إيقاف الحساب." else "تم إعادة تفعيل الحساب.") {
            requireApi().updateAdminUser(userId, UpdateAdminUserRequest(suspended = suspended))
        }
    }

    fun settleLedger(ledgerId: String) {
        runAction("تمت تسوية القيد المالي وتحديث رصيد السائق.") {
            requireApi().settleLedgerEntry(ledgerId)
        }
    }

    fun updatePayoutStatus(payoutId: String, status: String, note: String? = null) {
        val label = when (status) {
            "PAID" -> "تم تأكيد تحويل مستحقات المندوب."
            "APPROVED" -> "تم اعتماد طلب السحب."
            else -> "تم رفض طلب السحب."
        }
        runAction(label) {
            requireApi().updateAdminPayout(payoutId, UpdateAdminPayoutRequest(status = status, note = note))
        }
    }

    fun saveSettings(request: UpdateSettingsRequest) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val res = requireApi().updateAdminSettings(request)
                if (firestoreSync.isAvailable() && firebaseAuth.currentUserId() != null) {
                    val s = res.settings
                    firestoreSync.syncAppConfig(
                        brandName = s.brandName,
                        brandNameEn = s.brandNameEn,
                        primaryHex = s.primaryHex,
                        secondaryHex = s.secondaryHex,
                        commissionPercent = s.defaultCommissionPercent,
                        defaultDeliveryFee = s.defaultDeliveryFee,
                        defaultDriverPayout = s.defaultDriverPayout,
                        cancellationPolicy = s.cancellationPolicy,
                        supportPhone = s.supportPhone,
                        supportWhatsapp = s.supportWhatsapp,
                    )
                }
                res.settings
            }.onSuccess { updated ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        settings = updated,
                        infoMessage = "تم حفظ الإعدادات العامة بنجاح.",
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
            }
        }
    }

    fun upsertCoupon(code: String, discountPercent: Double, maxDiscount: Double, minOrder: Double) {
        runAction("تم حفظ كوبون الخصم.") {
            requireApi().upsertCoupon(
                CreateCouponRequest(
                    code = code.trim().uppercase(),
                    discountPercent = discountPercent,
                    maxDiscount = maxDiscount,
                    minOrder = minOrder,
                ),
            )
        }
    }

    fun deleteCoupon(code: String) {
        runAction("تم حذف الكوبون.") {
            requireApi().deleteCoupon(code)
        }
    }

    fun upsertZone(nameAr: String, city: String, deliveryFee: Double, driverPayout: Double, estMinutes: Int) {
        runAction("تم إضافة منطقة التوصيل.") {
            requireApi().upsertZone(
                CreateZoneRequest(
                    nameAr = nameAr.trim(),
                    city = city.trim(),
                    deliveryFee = deliveryFee,
                    driverPayout = driverPayout,
                    estimatedMinutes = estMinutes,
                ),
            )
        }
    }

    private fun runAction(successMsg: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { block() }
                .onSuccess {
                    _state.update { it.copy(infoMessage = successMsg) }
                    refreshAll()
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = WaselApiClient.extractErrorMessage(err)) }
                }
        }
    }

    private data class AdminSnapshot(
        val overview: AdminOverviewResponse,
        val stores: List<AdminStoreDto>,
        val drivers: List<AdminDriverDto>,
        val users: List<AdminUserDto>,
        val orders: List<OrderDto>,
        val ledger: List<AdminLedgerEntryDto>,
        val payouts: List<DriverPayoutDto>,
        val coupons: List<CouponDto>,
        val zones: List<ZoneDto>,
        val settings: AppSettingsDto,
    )
}
