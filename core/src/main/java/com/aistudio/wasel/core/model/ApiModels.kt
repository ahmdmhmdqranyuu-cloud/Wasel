package com.aistudio.wasel.core.model

import com.squareup.moshi.Json

data class HealthResponse(
    val ok: Boolean = false,
    val service: String = "",
    val version: String = "",
)

data class UserDto(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "",
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String,
    val role: String,
    val vehicleType: String? = null,
    val vehiclePlate: String? = null,
    val payoutAccount: String? = null,
    val zoneId: String? = null,
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class AuthResponse(
    val token: String = "",
    val user: UserDto = UserDto(),
)

data class UserProfileResponse(val user: UserDto = UserDto())

data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null,
)

data class OkResponse(
    val ok: Boolean = false,
    val status: String = "",
    val prepMinutes: Int? = null,
    val paymentStatus: String? = null,
    val availabilityStatus: String? = null,
)

data class IdStatusResponse(
    val id: String = "",
    val status: String = "",
)

data class CategoryDto(
    val id: String = "",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "name_en") val nameEn: String = "",
    @Json(name = "icon_key") val iconKey: String = "store",
    @Json(name = "sort_order") val sortOrder: Int = 0,
    val active: Int = 1,
)

data class CategoriesResponse(val categories: List<CategoryDto> = emptyList())

data class ZoneDto(
    val id: String = "",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "name_en") val nameEn: String = "",
    val city: String = "",
    @Json(name = "delivery_fee") val deliveryFee: Double = 0.0,
    @Json(name = "driver_payout") val driverPayout: Double = 0.0,
    @Json(name = "estimated_minutes") val estimatedMinutes: Int = 35,
)

data class ZonesResponse(val zones: List<ZoneDto> = emptyList())

data class StoreDto(
    val id: String = "",
    @Json(name = "owner_id") val ownerId: String = "",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "name_en") val nameEn: String = "",
    @Json(name = "description_ar") val descriptionAr: String = "",
    @Json(name = "category_id") val categoryId: String = "general",
    val phone: String = "",
    val address: String = "",
    @Json(name = "zone_id") val zoneId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @Json(name = "logo_url") val logoUrl: String = "",
    @Json(name = "cover_url") val coverUrl: String = "",
    @Json(name = "open_hours") val openHours: String = "09:00 - 23:00",
    @Json(name = "open_now") val openNow: Int = 1,
    @Json(name = "delivery_type") val deliveryType: String = "PLATFORM",
    @Json(name = "delivery_fee") val deliveryFee: Double = 20.0,
    @Json(name = "min_order") val minOrder: Double = 0.0,
    @Json(name = "estimated_minutes") val estimatedMinutes: Int = 30,
    @Json(name = "commission_percent") val commissionPercent: Double = -1.0,
    val featured: Int = 0,
    val status: String = "PENDING",
    @Json(name = "rating_avg") val ratingAvg: Double = 0.0,
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "product_count") val productCount: Int = 0,
) {
    val isOpen: Boolean get() = openNow == 1
}

data class StoresResponse(val stores: List<StoreDto> = emptyList())
data class StoreDetailResponse(val store: StoreDto = StoreDto())

data class CreateStoreRequest(
    val nameAr: String,
    val nameEn: String = "",
    val descriptionAr: String = "",
    val categoryId: String = "general",
    val phone: String = "",
    val address: String,
    val zoneId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val openHours: String = "09:00 - 23:00",
    val deliveryFee: Double = 20.0,
    val minOrder: Double = 0.0,
)

data class UpdateStoreRequest(
    val nameAr: String? = null,
    val descriptionAr: String? = null,
    val openHours: String? = null,
    val openNow: Boolean? = null,
    val phone: String? = null,
    val logoUrl: String? = null,
    val coverUrl: String? = null,
)

data class ProductDto(
    val id: String = "",
    @Json(name = "store_id") val storeId: String = "",
    @Json(name = "owner_id") val ownerId: String = "",
    @Json(name = "category_id") val categoryId: String = "general",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "name_en") val nameEn: String = "",
    @Json(name = "description_ar") val descriptionAr: String = "",
    val price: Double = 0.0,
    @Json(name = "original_price") val originalPrice: Double = 0.0,
    @Json(name = "image_url") val imageUrl: String = "",
    val stock: Int = 0,
    val available: Int = 1,
    val bestseller: Int = 0,
) {
    val isAvailable: Boolean get() = available == 1
}

data class ProductsResponse(val products: List<ProductDto> = emptyList())

data class CreateProductRequest(
    val nameAr: String,
    val nameEn: String = "",
    val descriptionAr: String = "",
    val categoryId: String = "",
    val price: Double,
    val originalPrice: Double = 0.0,
    val imageUrl: String = "",
    val stock: Int = 0,
)

data class UpdateProductRequest(
    val nameAr: String? = null,
    val price: Double? = null,
    val originalPrice: Double? = null,
    val stock: Int? = null,
    val available: Boolean? = null,
    val imageUrl: String? = null,
)

data class OrderItemRequest(
    val productId: String,
    val qty: Int,
)

data class OrderItemDto(
    val productId: String = "",
    val name: String = "",
    val qty: Int = 0,
    val unitPrice: Double = 0.0,
)

data class CreateOrderRequest(
    val storeId: String,
    val items: List<OrderItemRequest>,
    val deliveryAddress: String,
    val customerPhone: String,
    val customerLat: Double = 0.0,
    val customerLng: Double = 0.0,
    val couponCode: String? = null,
    val notes: String = "",
)

data class CreatedOrderSummary(
    val id: String = "",
    val status: String = "PENDING",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val vendorNet: Double = 0.0,
    val driverPayout: Double = 0.0,
    val total: Double = 0.0,
    val items: List<OrderItemDto> = emptyList(),
)

data class CreateOrderResponse(val order: CreatedOrderSummary = CreatedOrderSummary())

data class OrderDto(
    val id: String = "",
    @Json(name = "customer_id") val customerId: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customer_phone") val customerPhone: String = "",
    @Json(name = "delivery_address") val deliveryAddress: String = "",
    @Json(name = "customer_lat") val customerLat: Double = 0.0,
    @Json(name = "customer_lng") val customerLng: Double = 0.0,
    @Json(name = "store_id") val storeId: String = "",
    @Json(name = "store_owner_id") val storeOwnerId: String = "",
    @Json(name = "store_name") val storeName: String = "",
    @Json(name = "store_lat") val storeLat: Double = 0.0,
    @Json(name = "store_lng") val storeLng: Double = 0.0,
    @Json(name = "driver_id") val driverId: String = "",
    @Json(name = "driver_name") val driverName: String = "",
    @Json(name = "driver_phone") val driverPhone: String = "",
    @Json(name = "driver_lat") val driverLat: Double = 0.0,
    @Json(name = "driver_lng") val driverLng: Double = 0.0,
    @Json(name = "delivery_type") val deliveryType: String = "PLATFORM",
    @Json(name = "items_json") val itemsJson: String = "[]",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    @Json(name = "coupon_code") val couponCode: String = "",
    @Json(name = "delivery_fee") val deliveryFee: Double = 0.0,
    @Json(name = "commission_amount") val commissionAmount: Double = 0.0,
    @Json(name = "vendor_net") val vendorNet: Double = 0.0,
    @Json(name = "driver_payout") val driverPayout: Double = 0.0,
    val total: Double = 0.0,
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "prep_minutes") val prepMinutes: Int = 20,
    val notes: String = "",
    @Json(name = "reject_reason") val rejectReason: String = "",
    val status: String = "PENDING",
    @Json(name = "created_at") val createdAt: Long = 0L,
    @Json(name = "updated_at") val updatedAt: Long = 0L,
)

data class OrdersResponse(
    val orders: List<OrderDto> = emptyList(),
    val note: String? = null,
)

data class OrderHistoryDto(
    val status: String = "",
    @Json(name = "actor_role") val actorRole: String = "",
    val note: String = "",
    @Json(name = "created_at") val createdAt: Long = 0L,
)

data class OrderDetailResponse(val order: OrderDto = OrderDto())

data class OrderTrackingResponse(
    val order: OrderDto = OrderDto(),
    val history: List<OrderHistoryDto> = emptyList(),
)

data class AcceptOrderRequest(val prepMinutes: Int)
data class ReasonRequest(val reason: String)

data class ReviewRequest(
    val rating: Int,
    val comment: String = "",
    val targetType: String = "STORE",
)

data class ReviewResponse(
    val id: String = "",
    val rating: Int = 5,
    val targetType: String = "STORE",
    val targetId: String = "",
)

data class NotificationDto(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    @Json(name = "order_id") val orderId: String = "",
    @Json(name = "read_flag") val readFlag: Int = 0,
    @Json(name = "created_at") val createdAt: Long = 0L,
) {
    val isRead: Boolean get() = readFlag == 1
}

data class NotificationsResponse(val notifications: List<NotificationDto> = emptyList())

data class NearbyDriverDto(
    @Json(name = "user_id") val userId: String = "",
    val name: String = "",
    @Json(name = "vehicle_type") val vehicleType: String = "MOTORCYCLE",
    @Json(name = "vehicle_plate") val vehiclePlate: String = "",
    @Json(name = "zone_id") val zoneId: String = "",
    @Json(name = "availability_status") val availabilityStatus: String = "AVAILABLE",
    @Json(name = "last_lat") val lastLat: Double = 0.0,
    @Json(name = "last_lng") val lastLng: Double = 0.0,
    @Json(name = "completed_deliveries") val completedDeliveries: Int = 0,
    @Json(name = "distance_km") val distanceKm: Double = 0.0,
    @Json(name = "eta_minutes") val etaMinutes: Int = 0,
)

data class NearbyDriversResponse(val drivers: List<NearbyDriverDto> = emptyList())

data class DeviceTokenRequest(
    val fcmToken: String,
    val platform: String = "android",
)

data class MerchantReportDto(
    @Json(name = "delivered_orders") val deliveredOrders: Int = 0,
    @Json(name = "gross_sales") val grossSales: Double = 0.0,
    @Json(name = "total_commission") val totalCommission: Double = 0.0,
    @Json(name = "net_earnings") val netEarnings: Double = 0.0,
)

data class MerchantReportResponse(val report: MerchantReportDto = MerchantReportDto())

data class DriverProfileDto(
    @Json(name = "user_id") val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    @Json(name = "vehicle_type") val vehicleType: String = "MOTORCYCLE",
    @Json(name = "vehicle_plate") val vehiclePlate: String = "",
    @Json(name = "payout_account") val payoutAccount: String = "",
    @Json(name = "zone_id") val zoneId: String = "",
    @Json(name = "approval_status") val approvalStatus: String = "PENDING",
    @Json(name = "availability_status") val availabilityStatus: String = "OFFLINE",
    @Json(name = "last_lat") val lastLat: Double = 0.0,
    @Json(name = "last_lng") val lastLng: Double = 0.0,
    @Json(name = "completed_deliveries") val completedDeliveries: Int = 0,
    @Json(name = "total_earnings") val totalEarnings: Double = 0.0,
    @Json(name = "unsettled_balance") val unsettledBalance: Double = 0.0,
)

data class DriverProfileResponse(val driver: DriverProfileDto? = null)

data class AvailabilityRequest(val status: String)

data class LocationUpdateRequest(
    val lat: Double,
    val lng: Double,
    val orderId: String? = null,
)

data class DriverEarningsSummaryDto(
    @Json(name = "completed_deliveries") val completedDeliveries: Int = 0,
    @Json(name = "total_earnings") val totalEarnings: Double = 0.0,
    @Json(name = "unsettled_balance") val unsettledBalance: Double = 0.0,
)

data class LedgerEntryDto(
    val id: String = "",
    @Json(name = "order_id") val orderId: String = "",
    @Json(name = "driver_payout") val driverPayout: Double = 0.0,
    @Json(name = "total_collected") val totalCollected: Double = 0.0,
    val status: String = "RECORDED",
    @Json(name = "created_at") val createdAt: Long = 0L,
)

data class DriverEarningsResponse(
    val summary: DriverEarningsSummaryDto = DriverEarningsSummaryDto(),
    val entries: List<LedgerEntryDto> = emptyList(),
)

data class UploadResponse(
    @Json(name = "file_id") val fileId: String = "",
    val url: String = "",
)

data class ApiErrorResponse(val error: String = "")

// === Global Settings & Admin Dashboard DTOs ===

data class AppSettingsDto(
    val id: String = "global",
    @Json(name = "brand_name") val brandName: String = "واصل",
    @Json(name = "brand_name_en") val brandNameEn: String = "Wasel",
    @Json(name = "primary_hex") val primaryHex: String = "#E1481F",
    @Json(name = "secondary_hex") val secondaryHex: String = "#0F8A6E",
    @Json(name = "default_commission_percent") val defaultCommissionPercent: Double = 10.0,
    @Json(name = "default_delivery_fee") val defaultDeliveryFee: Double = 20.0,
    @Json(name = "default_driver_payout") val defaultDriverPayout: Double = 15.0,
    @Json(name = "cancellation_policy") val cancellationPolicy: String = "",
    @Json(name = "support_phone") val supportPhone: String = "",
    @Json(name = "support_whatsapp") val supportWhatsapp: String = "",
    @Json(name = "updated_at") val updatedAt: Long = 0L,
)

data class AppSettingsResponse(val settings: AppSettingsDto = AppSettingsDto())

data class UpdateSettingsRequest(
    val brandName: String? = null,
    val brandNameEn: String? = null,
    val primaryHex: String? = null,
    val secondaryHex: String? = null,
    val defaultCommissionPercent: Double? = null,
    val defaultDeliveryFee: Double? = null,
    val defaultDriverPayout: Double? = null,
    val cancellationPolicy: String? = null,
    val supportPhone: String? = null,
    val supportWhatsapp: String? = null,
)

data class UpdateSettingsResponse(
    val ok: Boolean = false,
    val settings: AppSettingsDto = AppSettingsDto(),
)

data class AdminFinancialSummaryDto(
    val orders: Int = 0,
    val gross: Double = 0.0,
    val commission: Double = 0.0,
    @Json(name = "driver_payouts") val driverPayouts: Double = 0.0,
)

data class AdminOverviewResponse(
    val users: Int = 0,
    val stores: Int = 0,
    val drivers: Int = 0,
    @Json(name = "pending_stores") val pendingStores: Int = 0,
    @Json(name = "pending_drivers") val pendingDrivers: Int = 0,
    @Json(name = "active_orders") val activeOrders: Int = 0,
    val financial: AdminFinancialSummaryDto = AdminFinancialSummaryDto(),
)

data class AdminStoreDto(
    val id: String = "",
    @Json(name = "owner_id") val ownerId: String = "",
    @Json(name = "owner_name") val ownerName: String = "",
    @Json(name = "owner_email") val ownerEmail: String = "",
    @Json(name = "name_ar") val nameAr: String = "",
    @Json(name = "category_id") val categoryId: String = "general",
    val address: String = "",
    val phone: String = "",
    @Json(name = "commission_percent") val commissionPercent: Double = -1.0,
    val featured: Int = 0,
    val status: String = "PENDING",
    @Json(name = "open_now") val openNow: Int = 1,
    @Json(name = "rating_avg") val ratingAvg: Double = 0.0,
    @Json(name = "rating_count") val ratingCount: Int = 0,
) {
    val isFeatured: Boolean get() = featured == 1
}

data class AdminStoresResponse(val stores: List<AdminStoreDto> = emptyList())

data class UpdateAdminStoreRequest(
    val status: String? = null,
    val featured: Boolean? = null,
    val commissionPercent: Double? = null,
)

data class AdminDriverDto(
    @Json(name = "user_id") val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val suspended: Int = 0,
    @Json(name = "vehicle_type") val vehicleType: String = "MOTORCYCLE",
    @Json(name = "vehicle_plate") val vehiclePlate: String = "",
    @Json(name = "payout_account") val payoutAccount: String = "",
    @Json(name = "approval_status") val approvalStatus: String = "PENDING",
    @Json(name = "availability_status") val availabilityStatus: String = "OFFLINE",
    @Json(name = "completed_deliveries") val completedDeliveries: Int = 0,
    @Json(name = "total_earnings") val totalEarnings: Double = 0.0,
    @Json(name = "unsettled_balance") val unsettledBalance: Double = 0.0,
)

data class AdminDriversResponse(val drivers: List<AdminDriverDto> = emptyList())

data class UpdateAdminDriverRequest(val approvalStatus: String)

data class AdminUserDto(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "CUSTOMER",
    val suspended: Int = 0,
    @Json(name = "created_at") val createdAt: Long = 0L,
) {
    val isSuspended: Boolean get() = suspended == 1
}

data class AdminUsersResponse(val users: List<AdminUserDto> = emptyList())

data class UpdateAdminUserRequest(val suspended: Boolean)

data class AdminLedgerEntryDto(
    val id: String = "",
    @Json(name = "order_id") val orderId: String = "",
    @Json(name = "store_id") val storeId: String = "",
    @Json(name = "driver_id") val driverId: String = "",
    @Json(name = "gross_amount") val grossAmount: Double = 0.0,
    @Json(name = "commission_amount") val commissionAmount: Double = 0.0,
    @Json(name = "vendor_net") val vendorNet: Double = 0.0,
    @Json(name = "driver_payout") val driverPayout: Double = 0.0,
    @Json(name = "total_collected") val totalCollected: Double = 0.0,
    val status: String = "RECORDED",
    @Json(name = "created_at") val createdAt: Long = 0L,
)

data class AdminLedgerResponse(val entries: List<AdminLedgerEntryDto> = emptyList())

data class CouponDto(
    val code: String = "",
    @Json(name = "discount_percent") val discountPercent: Double = 0.0,
    @Json(name = "max_discount") val maxDiscount: Double = 0.0,
    @Json(name = "min_order") val minOrder: Double = 0.0,
    val active: Int = 1,
)

data class CouponsResponse(val coupons: List<CouponDto> = emptyList())

data class CreateCouponRequest(
    val code: String,
    val discountPercent: Double,
    val maxDiscount: Double = 0.0,
    val minOrder: Double = 0.0,
)

data class CreateZoneRequest(
    val nameAr: String,
    val nameEn: String = "",
    val city: String,
    val deliveryFee: Double = 20.0,
    val driverPayout: Double = 15.0,
    val estimatedMinutes: Int = 35,
)

data class DriverPayoutDto(
    val id: String = "",
    @Json(name = "driver_id") val driverId: String = "",
    @Json(name = "driver_name") val driverName: String = "",
    @Json(name = "driver_phone") val driverPhone: String = "",
    val amount: Double = 0.0,
    @Json(name = "payout_account") val payoutAccount: String = "",
    val status: String = "PENDING",
    val note: String = "",
    @Json(name = "created_at") val createdAt: Long = 0L,
    @Json(name = "updated_at") val updatedAt: Long = 0L,
)

data class DriverPayoutResponse(val payout: DriverPayoutDto = DriverPayoutDto())
data class DriverPayoutsResponse(val payouts: List<DriverPayoutDto> = emptyList())

data class CreatePayoutRequest(
    val amount: Double,
    val payoutAccount: String? = null,
    val note: String = "",
)

data class UpdateAdminPayoutRequest(
    val status: String,
    val note: String? = null,
)
