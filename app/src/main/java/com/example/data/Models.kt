package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "ahmdmhmdqrany11@gmail.com"
const val DEFAULT_WORKER_URL = "https://fashn.ahmdmhmdqrany1.workers.dev/"

enum class DeliveryType { PLATFORM, STORE }
enum class StoreStatus { PENDING, APPROVED, SUSPENDED }
enum class ApprovalStatus { PENDING, APPROVED, SUSPENDED }
enum class DriverAvailability { ONLINE, AVAILABLE, BUSY, OFFLINE, SUSPENDED }
enum class PaymentStatus { PENDING, COLLECTED }
enum class LedgerType { ORDER_SALE, PLATFORM_COMMISSION, DRIVER_PAYOUT, SETTLEMENT }
enum class ReviewTarget { STORE, PRODUCT, DRIVER }
enum class TicketStatus { OPEN, IN_PROGRESS, RESOLVED }

enum class OrderStatus {
    PENDING,
    ACCEPTED,
    PREPARING,
    READY,
    WAITING_FOR_DRIVER,
    DRIVER_ASSIGNED,
    PICKED_UP,
    ON_THE_WAY,
    DELIVERED,
    CANCELLED,
    FAILED;

    fun isTerminal(): Boolean = this == DELIVERED || this == CANCELLED || this == FAILED
}

inline fun <reified T : Enum<T>> enumFromName(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val brandName: String = "واصل",
    val brandNameEn: String = "Wasel",
    val logoUrl: String = "",
    val primaryHex: String = "#E1481F",
    val secondaryHex: String = "#0F8A6E",
    val commissionPercent: Double = 10.0,
    val defaultDeliveryFee: Double = 20.0,
    val defaultDriverPayout: Double = 15.0,
    val cancellationPolicy: String = "يمكن إلغاء الطلب مجاناً قبل قبول المتجر فقط.",
    val workerBaseUrl: String = DEFAULT_WORKER_URL,
    val supportPhone: String = "",
    val supportWhatsapp: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val iconKey: String = "store",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val subtitleAr: String = "",
    val subtitleEn: String = "",
    val imageUrl: String = "",
    val targetCategoryId: String = "",
    val targetStoreId: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountPercent: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val minOrder: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryZone(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val city: String = "",
    val deliveryFee: Double = 20.0,
    val driverPayout: Double = 15.0,
    val estimatedMinutes: Long = 35L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    val label: String = "",
    val details: String = "",
    val zoneId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "label" to label,
        "details" to details,
        "zoneId" to zoneId,
        "lat" to lat,
        "lng" to lng,
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val preferredLang: String = "ar",
    val favoriteStoreIds: List<String> = emptyList(),
    val favoriteProductIds: List<String> = emptyList(),
    val addresses: List<Map<String, Any>> = emptyList(),
    val role: String = "CUSTOMER",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedAddresses(): List<SavedAddress> = addresses.mapNotNull { map ->
        val label = map["label"] as? String ?: return@mapNotNull null
        val details = map["details"] as? String ?: ""
        val zoneId = map["zoneId"] as? String ?: ""
        val lat = (map["lat"] as? Number)?.toDouble() ?: 0.0
        val lng = (map["lng"] as? Number)?.toDouble() ?: 0.0
        SavedAddress(label, details, zoneId, lat, lng)
    }
}

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val descriptionAr: String = "",
    val categoryId: String = "",
    val phone: String = "",
    val address: String = "",
    val zoneId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val logoUrl: String = "",
    val coverUrl: String = "",
    val deliveryType: String = DeliveryType.PLATFORM.name,
    val deliveryFee: Double = 20.0,
    val minOrder: Double = 0.0,
    val estimatedMinutes: Long = 35L,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val openNow: Boolean = true,
    val featured: Boolean = false,
    val status: String = StoreStatus.PENDING.name,
    val commissionPercent: Double = -1.0, // < 0 inherits platform default
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveCommission(defaultPercent: Double): Double =
        if (commissionPercent >= 0.0) commissionPercent else defaultPercent
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val ownerId: String = "",
    val categoryId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val descriptionAr: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val imageUrls: List<String> = emptyList(),
    val stock: Long = 0L,
    val available: Boolean = true,
    val bestseller: Boolean = false,
    val options: List<String> = emptyList(),
    val addons: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun discountPercent(): Int {
        if (originalPrice <= price || originalPrice <= 0.0) return 0
        return (((originalPrice - price) / originalPrice) * 100.0).toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class MarketplaceOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val customerLat: Double = 0.0,
    val customerLng: Double = 0.0,
    val storeId: String = "",
    val storeOwnerId: String = "",
    val storeName: String = "",
    val storeLat: Double = 0.0,
    val storeLng: Double = 0.0,
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverLat: Double = 0.0,
    val driverLng: Double = 0.0,
    val deliveryType: String = DeliveryType.PLATFORM.name,
    val zoneId: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val couponCode: String = "",
    val deliveryFee: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val vendorNet: Double = 0.0,
    val driverPayout: Double = 0.0,
    val total: Double = 0.0,
    val paymentMethod: String = "CASH_ON_DELIVERY",
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val notes: String = "",
    val rejectReason: String = "",
    val status: String = OrderStatus.PENDING.name,
    val statusHistory: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedStatus(): OrderStatus = enumFromName(status, OrderStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class DriverProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val address: String = "",
    val vehicleType: String = "MOTORCYCLE",
    val vehiclePlate: String = "",
    val documentUrl: String = "",
    val payoutAccount: String = "",
    val zoneId: String = "",
    val availabilityStatus: String = DriverAvailability.OFFLINE.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val activeOrderCount: Long = 0L,
    val completedDeliveries: Long = 0L,
    val totalEarnings: Double = 0.0,
    val unsettledBalance: Double = 0.0,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val lastLat: Double = 0.0,
    val lastLng: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DriverPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val zoneId: String = "",
    val availabilityStatus: String = DriverAvailability.OFFLINE.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val activeOrderCount: Long = 0L,
    val lastLat: Double = 0.0,
    val lastLng: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val storeId: String = "",
    val storeOwnerId: String = "",
    val driverId: String = "",
    val type: String = LedgerType.ORDER_SALE.name,
    val amount: Double = 0.0,
    val grossAmount: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val vendorNet: Double = 0.0,
    val driverPayout: Double = 0.0,
    val status: String = "RECORDED",
    val note: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val orderId: String = "",
    val targetType: String = ReviewTarget.STORE.name,
    val targetId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val orderId: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val role: String = "CUSTOMER",
    val title: String = "",
    val body: String = "",
    val type: String = "",
    val orderId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CartItem(
    val product: Product,
    val store: Store,
    val qty: Int = 1,
    val selectedOption: String = "",
    val selectedAddons: List<String> = emptyList(),
    val note: String = "",
) {
    fun toOrderMap(): Map<String, Any> = mapOf(
        "productId" to product.id,
        "name" to product.nameAr,
        "qty" to qty,
        "unitPrice" to product.price,
        "option" to selectedOption,
        "addons" to selectedAddons.joinToString(", "),
        "note" to note,
    )
}

data class DefaultCategorySeed(
    val slug: String,
    val nameAr: String,
    val nameEn: String,
    val iconKey: String,
)

val DEFAULT_CATEGORIES: List<DefaultCategorySeed> = listOf(
    DefaultCategorySeed("restaurants", "المطاعم", "Restaurants", "restaurant"),
    DefaultCategorySeed("fast_food", "الوجبات السريعة", "Fast Food", "fastfood"),
    DefaultCategorySeed("sweets_bakery", "الحلويات والمخابز", "Sweets & Bakery", "bakery"),
    DefaultCategorySeed("supermarket", "السوبر ماركت", "Supermarket", "supermarket"),
    DefaultCategorySeed("grocery", "البقالة", "Grocery", "grocery"),
    DefaultCategorySeed("fruits_veg", "الخضروات والفاكهة", "Fruits & Veg", "eco"),
    DefaultCategorySeed("meat_poultry", "اللحوم والدواجن", "Meat & Poultry", "meat"),
    DefaultCategorySeed("seafood", "الأسماك", "Seafood", "fish"),
    DefaultCategorySeed("drinks", "المشروبات", "Drinks", "drink"),
    DefaultCategorySeed("pharmacy", "الصيدليات", "Pharmacies", "pharmacy"),
    DefaultCategorySeed("cosmetics", "مستحضرات التجميل", "Cosmetics", "beauty"),
    DefaultCategorySeed("perfumes", "العطور", "Perfumes", "perfume"),
    DefaultCategorySeed("clothing", "الملابس", "Clothing", "clothing"),
    DefaultCategorySeed("shoes", "الأحذية", "Shoes", "shoes"),
    DefaultCategorySeed("accessories", "الإكسسوارات", "Accessories", "watch"),
    DefaultCategorySeed("phones", "الهواتف", "Phones", "phone"),
    DefaultCategorySeed("electronics", "الإلكترونيات", "Electronics", "electronics"),
    DefaultCategorySeed("appliances", "الأجهزة المنزلية", "Home Appliances", "appliance"),
    DefaultCategorySeed("cleaning", "المنظفات", "Cleaning", "cleaning"),
    DefaultCategorySeed("spices", "العطارة", "Spices & Herbs", "spice"),
    DefaultCategorySeed("general", "متاجر متنوعة", "General Stores", "store"),
)
