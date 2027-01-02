package com.aistudio.wasel.core.network

import com.aistudio.wasel.core.model.AcceptOrderRequest
import com.aistudio.wasel.core.model.AdminDriversResponse
import com.aistudio.wasel.core.model.AdminLedgerResponse
import com.aistudio.wasel.core.model.AdminOverviewResponse
import com.aistudio.wasel.core.model.AdminStoresResponse
import com.aistudio.wasel.core.model.AdminUsersResponse
import com.aistudio.wasel.core.model.AppSettingsResponse
import com.aistudio.wasel.core.model.AuthResponse
import com.aistudio.wasel.core.model.AvailabilityRequest
import com.aistudio.wasel.core.model.CategoriesResponse
import com.aistudio.wasel.core.model.CouponsResponse
import com.aistudio.wasel.core.model.CreateCouponRequest
import com.aistudio.wasel.core.model.CreateOrderRequest
import com.aistudio.wasel.core.model.CreateOrderResponse
import com.aistudio.wasel.core.model.CreateProductRequest
import com.aistudio.wasel.core.model.CreateStoreRequest
import com.aistudio.wasel.core.model.CreateZoneRequest
import com.aistudio.wasel.core.model.DeviceTokenRequest
import com.aistudio.wasel.core.model.CreatePayoutRequest
import com.aistudio.wasel.core.model.DriverEarningsResponse
import com.aistudio.wasel.core.model.DriverPayoutResponse
import com.aistudio.wasel.core.model.DriverPayoutsResponse
import com.aistudio.wasel.core.model.DriverProfileResponse
import com.aistudio.wasel.core.model.HealthResponse
import com.aistudio.wasel.core.model.IdStatusResponse
import com.aistudio.wasel.core.model.LocationUpdateRequest
import com.aistudio.wasel.core.model.LoginRequest
import com.aistudio.wasel.core.model.MerchantReportResponse
import com.aistudio.wasel.core.model.NearbyDriversResponse
import com.aistudio.wasel.core.model.NotificationsResponse
import com.aistudio.wasel.core.model.OkResponse
import com.aistudio.wasel.core.model.OrderDetailResponse
import com.aistudio.wasel.core.model.OrderTrackingResponse
import com.aistudio.wasel.core.model.OrdersResponse
import com.aistudio.wasel.core.model.ProductsResponse
import com.aistudio.wasel.core.model.ReasonRequest
import com.aistudio.wasel.core.model.RegisterRequest
import com.aistudio.wasel.core.model.ReviewRequest
import com.aistudio.wasel.core.model.ReviewResponse
import com.aistudio.wasel.core.model.StoreDetailResponse
import com.aistudio.wasel.core.model.StoresResponse
import com.aistudio.wasel.core.model.UpdateAdminDriverRequest
import com.aistudio.wasel.core.model.UpdateAdminPayoutRequest
import com.aistudio.wasel.core.model.UpdateAdminStoreRequest
import com.aistudio.wasel.core.model.UpdateAdminUserRequest
import com.aistudio.wasel.core.model.UpdateProductRequest
import com.aistudio.wasel.core.model.UpdateProfileRequest
import com.aistudio.wasel.core.model.UpdateSettingsRequest
import com.aistudio.wasel.core.model.UpdateSettingsResponse
import com.aistudio.wasel.core.model.UpdateStoreRequest
import com.aistudio.wasel.core.model.UploadResponse
import com.aistudio.wasel.core.model.UserProfileResponse
import com.aistudio.wasel.core.model.ZonesResponse
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface WaselApiService {
    @GET("v1/health")
    suspend fun health(): HealthResponse

    // Auth & Devices
    @POST("v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("v1/auth/me")
    suspend fun getMe(): UserProfileResponse

    @PATCH("v1/auth/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): UserProfileResponse

    @POST("v1/auth/refresh")
    suspend fun refreshToken(): AuthResponse

    @POST("v1/devices/register")
    suspend fun registerDevice(@Body body: DeviceTokenRequest): OkResponse

    @GET("v1/notifications")
    suspend fun getNotifications(): NotificationsResponse

    @PATCH("v1/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: String): OkResponse

    // Public catalog
    @GET("v1/categories")
    suspend fun getCategories(): CategoriesResponse

    @GET("v1/zones")
    suspend fun getZones(): ZonesResponse

    @GET("v1/stores")
    suspend fun getStores(
        @Query("categoryId") categoryId: String? = null,
        @Query("q") q: String? = null,
    ): StoresResponse

    @GET("v1/stores/{id}")
    suspend fun getStoreDetail(@Path("id") storeId: String): StoreDetailResponse

    @GET("v1/stores/{id}/products")
    suspend fun getStoreProducts(@Path("id") storeId: String): ProductsResponse

    @GET("v1/drivers/nearby")
    suspend fun getNearbyDrivers(
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("radiusKm") radiusKm: Double? = null,
    ): NearbyDriversResponse

    // Customer orders
    @POST("v1/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): CreateOrderResponse

    @GET("v1/orders/my")
    suspend fun getMyOrders(): OrdersResponse

    @GET("v1/orders/{id}")
    suspend fun getOrderDetail(@Path("id") orderId: String): OrderDetailResponse

    @GET("v1/orders/{id}/tracking")
    suspend fun getOrderTracking(@Path("id") orderId: String): OrderTrackingResponse

    @POST("v1/orders/{id}/cancel")
    suspend fun cancelOrder(@Path("id") orderId: String, @Body body: ReasonRequest): OkResponse

    @POST("v1/orders/{id}/review")
    suspend fun reviewOrder(@Path("id") orderId: String, @Body body: ReviewRequest): ReviewResponse

    // Merchant
    @GET("v1/merchant/stores")
    suspend fun getMerchantStores(): StoresResponse

    @POST("v1/merchant/stores")
    suspend fun createStore(@Body body: CreateStoreRequest): IdStatusResponse

    @PATCH("v1/merchant/stores/{id}")
    suspend fun updateStore(@Path("id") storeId: String, @Body body: UpdateStoreRequest): OkResponse

    @GET("v1/merchant/stores/{id}/products")
    suspend fun getMerchantProducts(@Path("id") storeId: String): ProductsResponse

    @POST("v1/merchant/stores/{id}/products")
    suspend fun createProduct(@Path("id") storeId: String, @Body body: CreateProductRequest): IdStatusResponse

    @PATCH("v1/merchant/products/{id}")
    suspend fun updateProduct(@Path("id") productId: String, @Body body: UpdateProductRequest): OkResponse

    @DELETE("v1/merchant/products/{id}")
    suspend fun deleteProduct(@Path("id") productId: String): OkResponse

    @GET("v1/merchant/orders")
    suspend fun getMerchantOrders(): OrdersResponse

    @POST("v1/orders/{id}/accept")
    suspend fun acceptOrder(@Path("id") orderId: String, @Body body: AcceptOrderRequest): OkResponse

    @POST("v1/orders/{id}/reject")
    suspend fun rejectOrder(@Path("id") orderId: String, @Body body: ReasonRequest): OkResponse

    @POST("v1/orders/{id}/prepare")
    suspend fun prepareOrder(@Path("id") orderId: String): OkResponse

    @POST("v1/orders/{id}/ready")
    suspend fun markOrderReady(@Path("id") orderId: String): OkResponse

    @GET("v1/merchant/reports")
    suspend fun getMerchantReports(): MerchantReportResponse

    // Driver
    @GET("v1/driver/profile")
    suspend fun getDriverProfile(): DriverProfileResponse

    @PATCH("v1/driver/availability")
    suspend fun updateDriverAvailability(@Body body: AvailabilityRequest): OkResponse

    @POST("v1/driver/location")
    suspend fun updateDriverLocation(@Body body: LocationUpdateRequest): OkResponse

    @GET("v1/driver/orders/available")
    suspend fun getAvailableDriverOrders(): OrdersResponse

    @GET("v1/driver/orders/assigned")
    suspend fun getAssignedDriverOrders(): OrdersResponse

    @GET("v1/driver/earnings")
    suspend fun getDriverEarnings(): DriverEarningsResponse

    @GET("v1/driver/payouts")
    suspend fun getDriverPayouts(): DriverPayoutsResponse

    @POST("v1/driver/payouts")
    suspend fun requestDriverPayout(@Body body: CreatePayoutRequest): DriverPayoutResponse

    @POST("v1/orders/{id}/claim")
    suspend fun claimOrder(@Path("id") orderId: String): OkResponse

    @POST("v1/orders/{id}/arrived-store")
    suspend fun arrivedAtStore(@Path("id") orderId: String): OkResponse

    @POST("v1/orders/{id}/pickup")
    suspend fun pickupOrder(@Path("id") orderId: String): OkResponse

    @POST("v1/orders/{id}/on-the-way")
    suspend fun markOnTheWay(@Path("id") orderId: String): OkResponse

    @POST("v1/orders/{id}/deliver")
    suspend fun deliverOrder(@Path("id") orderId: String): OkResponse

    // Server-side image upload relay (zero Telegram token in client)
    @Multipart
    @POST("v1/upload")
    suspend fun uploadImage(@Part file: MultipartBody.Part): UploadResponse

    // Global settings
    @GET("v1/settings")
    suspend fun getSettings(): AppSettingsResponse

    // Admin
    @GET("v1/admin/overview")
    suspend fun getAdminOverview(): AdminOverviewResponse

    @PATCH("v1/admin/settings")
    suspend fun updateAdminSettings(@Body body: UpdateSettingsRequest): UpdateSettingsResponse

    @GET("v1/admin/stores")
    suspend fun getAdminStores(): AdminStoresResponse

    @PATCH("v1/admin/stores/{id}")
    suspend fun updateAdminStore(@Path("id") storeId: String, @Body body: UpdateAdminStoreRequest): OkResponse

    @GET("v1/admin/drivers")
    suspend fun getAdminDrivers(): AdminDriversResponse

    @PATCH("v1/admin/drivers/{id}")
    suspend fun updateAdminDriver(@Path("id") driverId: String, @Body body: UpdateAdminDriverRequest): OkResponse

    @GET("v1/admin/users")
    suspend fun getAdminUsers(): AdminUsersResponse

    @PATCH("v1/admin/users/{id}")
    suspend fun updateAdminUser(@Path("id") userId: String, @Body body: UpdateAdminUserRequest): OkResponse

    @GET("v1/admin/orders")
    suspend fun getAdminOrders(): OrdersResponse

    @GET("v1/admin/ledger")
    suspend fun getAdminLedger(): AdminLedgerResponse

    @PATCH("v1/admin/ledger/{id}")
    suspend fun settleLedgerEntry(@Path("id") ledgerId: String): OkResponse

    @GET("v1/admin/coupons")
    suspend fun getAdminCoupons(): CouponsResponse

    @POST("v1/admin/coupons")
    suspend fun upsertCoupon(@Body body: CreateCouponRequest): OkResponse

    @DELETE("v1/admin/coupons/{code}")
    suspend fun deleteCoupon(@Path("code") code: String): OkResponse

    @POST("v1/admin/zones")
    suspend fun upsertZone(@Body body: CreateZoneRequest): IdStatusResponse

    @GET("v1/admin/payouts")
    suspend fun getAdminPayouts(): DriverPayoutsResponse

    @PATCH("v1/admin/payouts/{id}")
    suspend fun updateAdminPayout(@Path("id") payoutId: String, @Body body: UpdateAdminPayoutRequest): OkResponse
}
