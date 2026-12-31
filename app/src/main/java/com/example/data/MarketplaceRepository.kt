package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<List<T>>.logAndRethrow(path: String): Flow<List<T>> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    private inline fun <reified T> Query.observeList(path: String): Flow<List<T>> =
        snapshots()
            .map { it.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(path)

    // === CONFIG & CATALOG ===
    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("main")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppConfig()
            }

    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories").observeList<Category>("categories")
            .map { list -> list.sortedBy { it.sortOrder } }

    fun observeBanners(): Flow<List<Banner>> =
        db.collection("banners").observeList<Banner>("banners")
            .map { list -> list.sortedBy { it.sortOrder } }

    fun observeCoupons(): Flow<List<Coupon>> =
        db.collection("coupons").observeList("coupons")

    fun observeZones(): Flow<List<DeliveryZone>> =
        db.collection("delivery_zones").observeList("delivery_zones")

    // === STORES & PRODUCTS (Query-aligned with firestore.rules) ===
    fun observeApprovedStores(): Flow<List<Store>> =
        db.collection("stores")
            .whereEqualTo("status", StoreStatus.APPROVED.name)
            .observeList("stores")

    fun observeMyStores(ownerId: String): Flow<List<Store>> =
        db.collection("stores")
            .whereEqualTo("ownerId", ownerId)
            .observeList("stores")

    fun observeAllStoresAdmin(): Flow<List<Store>> =
        db.collection("stores").observeList("stores")

    fun observeAvailableProducts(): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("available", true)
            .observeList("products")

    fun observeMyProducts(ownerId: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("ownerId", ownerId)
            .observeList("products")

    // === USERS ===
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null
            }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users").observeList("users")

    // === ORDERS ===
    fun observeCustomerOrders(customerId: String): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .whereEqualTo("customerId", customerId)
            .observeList<MarketplaceOrder>("orders")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeVendorOrders(ownerId: String): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .whereEqualTo("storeOwnerId", ownerId)
            .observeList<MarketplaceOrder>("orders")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeDriverAssignedOrders(driverId: String): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .whereEqualTo("driverId", driverId)
            .observeList<MarketplaceOrder>("orders")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAvailablePlatformOrders(): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .whereEqualTo("status", OrderStatus.WAITING_FOR_DRIVER.name)
            .whereEqualTo("deliveryType", DeliveryType.PLATFORM.name)
            .observeList<MarketplaceOrder>("orders")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAllOrdersAdmin(): Flow<List<MarketplaceOrder>> =
        db.collection("orders")
            .observeList<MarketplaceOrder>("orders")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    // === DRIVERS & PRESENCE ===
    fun observeMyDriverProfile(userId: String): Flow<DriverProfile?> =
        db.collection("drivers").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(DriverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null
            }

    fun observeAllDriversAdmin(): Flow<List<DriverProfile>> =
        db.collection("drivers").observeList("drivers")

    fun observeApprovedDriverPresence(): Flow<List<DriverPresence>> =
        db.collection("driver_presence")
            .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
            .observeList("driver_presence")

    // === LEDGER, REVIEWS, TICKETS, NOTIFICATIONS ===
    fun observeVendorLedger(ownerId: String): Flow<List<LedgerEntry>> =
        db.collection("ledger").whereEqualTo("storeOwnerId", ownerId)
            .observeList<LedgerEntry>("ledger")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeDriverLedger(driverId: String): Flow<List<LedgerEntry>> =
        db.collection("ledger").whereEqualTo("driverId", driverId)
            .observeList<LedgerEntry>("ledger")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAllLedgerAdmin(): Flow<List<LedgerEntry>> =
        db.collection("ledger")
            .observeList<LedgerEntry>("ledger")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeReviews(): Flow<List<Review>> =
        db.collection("reviews").observeList<Review>("reviews")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> =
        db.collection("tickets").whereEqualTo("userId", userId)
            .observeList<SupportTicket>("tickets")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAllTicketsAdmin(): Flow<List<SupportTicket>> =
        db.collection("tickets").observeList<SupportTicket>("tickets")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeMyNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("notifications").whereEqualTo("recipientId", userId)
            .observeList<AppNotification>("notifications")
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    // === MUTATIONS ===
    private suspend fun <T> safeWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    suspend fun ensureUserProfile(preferredLang: String): Result<Unit> = safeWrite(OperationType.CREATE, "users") {
        val user = auth.currentUser ?: error("Not signed in")
        val ref = db.collection("users").document(user.uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to user.uid,
                "name" to (user.displayName?.take(100)?.ifBlank { "مستخدم جديد" } ?: "مستخدم جديد"),
                "email" to (user.email.orEmpty().take(150)),
                "photoUrl" to (user.photoUrl?.toString().orEmpty().take(500)),
                "preferredLang" to if (preferredLang == "en") "en" else "ar",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
        }
    }

    suspend fun updateUserProfile(
        name: String,
        phone: String,
        preferredLang: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return safeWrite(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to name.trim().take(100).ifBlank { "مستخدم" },
                    "phone" to phone.trim().take(30),
                    "preferredLang" to if (preferredLang == "en") "en" else "ar",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun saveAddresses(addresses: List<SavedAddress>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return safeWrite(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf(
                    "addresses" to addresses.take(10).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun toggleFavoriteStore(current: List<String>, storeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val updated = if (storeId in current) current - storeId else (current + storeId).take(100)
        return safeWrite(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf("favoriteStoreIds" to updated, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun toggleFavoriteProduct(current: List<String>, productId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val updated = if (productId in current) current - productId else (current + productId).take(200)
        return safeWrite(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf("favoriteProductIds" to updated, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    // --- VENDOR STORE & PRODUCT ---
    suspend fun registerStore(store: Store): Result<String> = safeWrite(OperationType.CREATE, "stores") {
        val uid = requireUserId()
        val ref = db.collection("stores").document()
        val payload = mapOf(
            "ownerId" to uid,
            "nameAr" to store.nameAr.trim().take(100),
            "nameEn" to store.nameEn.trim().take(100),
            "descriptionAr" to store.descriptionAr.trim().take(600),
            "categoryId" to store.categoryId.ifBlank { "general" },
            "phone" to store.phone.trim().take(30),
            "address" to store.address.trim().take(250),
            "zoneId" to store.zoneId,
            "latitude" to store.latitude.coerceIn(-90.0, 90.0),
            "longitude" to store.longitude.coerceIn(-180.0, 180.0),
            "logoUrl" to store.logoUrl.take(500),
            "coverUrl" to store.coverUrl.take(500),
            "deliveryType" to DeliveryType.PLATFORM.name,
            "deliveryFee" to store.deliveryFee.coerceIn(0.0, 500.0),
            "minOrder" to store.minOrder.coerceIn(0.0, 10000.0),
            "estimatedMinutes" to store.estimatedMinutes.coerceIn(5L, 300L),
            "ratingAvg" to 0.0,
            "ratingCount" to 0L,
            "openNow" to true,
            "featured" to false,
            "status" to StoreStatus.PENDING.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun toggleStoreOpen(storeId: String, openNow: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "stores/$storeId") {
            db.collection("stores").document(storeId).update(
                mapOf("openNow" to openNow, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun updateStoreDetails(storeId: String, updates: Map<String, Any>): Result<Unit> =
        safeWrite(OperationType.UPDATE, "stores/$storeId") {
            db.collection("stores").document(storeId).update(
                updates + ("updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun saveProduct(product: Product): Result<String> = safeWrite(OperationType.WRITE, "products") {
        val uid = requireUserId()
        if (product.id.isBlank()) {
            val ref = db.collection("products").document()
            ref.set(
                mapOf(
                    "storeId" to product.storeId,
                    "ownerId" to uid,
                    "categoryId" to product.categoryId,
                    "nameAr" to product.nameAr.trim().take(120),
                    "nameEn" to product.nameEn.trim().take(120),
                    "descriptionAr" to product.descriptionAr.trim().take(800),
                    "price" to product.price.coerceAtLeast(0.5),
                    "originalPrice" to product.originalPrice.coerceAtLeast(0.0),
                    "imageUrls" to product.imageUrls.take(8),
                    "stock" to product.stock.coerceAtLeast(0L),
                    "available" to product.available,
                    "bestseller" to product.bestseller,
                    "options" to product.options.take(10),
                    "addons" to product.addons.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        } else {
            db.collection("products").document(product.id).update(
                mapOf(
                    "categoryId" to product.categoryId,
                    "nameAr" to product.nameAr.trim().take(120),
                    "nameEn" to product.nameEn.trim().take(120),
                    "descriptionAr" to product.descriptionAr.trim().take(800),
                    "price" to product.price.coerceAtLeast(0.5),
                    "originalPrice" to product.originalPrice.coerceAtLeast(0.0),
                    "imageUrls" to product.imageUrls.take(8),
                    "stock" to product.stock.coerceAtLeast(0L),
                    "available" to product.available,
                    "bestseller" to product.bestseller,
                    "options" to product.options.take(10),
                    "addons" to product.addons.take(10),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            product.id
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "products/$productId") {
            db.collection("products").document(productId).delete().await()
        }

    // --- ORDERS ---
    suspend fun placeOrder(
        store: Store,
        items: List<CartItem>,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        customerLat: Double,
        customerLng: Double,
        coupon: Coupon?,
        notes: String,
        config: AppConfig,
        zone: DeliveryZone?,
    ): Result<String> = safeWrite(OperationType.CREATE, "orders") {
        val uid = requireUserId()
        require(items.isNotEmpty()) { "السلة فارغة" }
        val subtotal = items.sumOf { it.product.price * it.qty }
        val deliveryFee = zone?.deliveryFee ?: store.deliveryFee.takeIf { it > 0 } ?: config.defaultDeliveryFee
        val driverPayout = zone?.driverPayout ?: config.defaultDriverPayout
        val deliveryType = enumFromName(store.deliveryType, DeliveryType.PLATFORM)
        val breakdown = AccountingEngine.calculateOrderTotals(
            subtotal = subtotal,
            coupon = coupon,
            deliveryFee = deliveryFee,
            commissionPercent = config.commissionPercent,
            driverPayout = driverPayout,
            deliveryType = deliveryType,
        )
        val ref = db.collection("orders").document()
        val historyEntry = mapOf(
            "status" to OrderStatus.PENDING.name,
            "by" to uid,
            "note" to "تم إنشاء الطلب",
            "at" to System.currentTimeMillis(),
        )
        val payload = mapOf(
            "customerId" to uid,
            "customerName" to customerName.trim().take(100),
            "customerPhone" to customerPhone.trim().take(30),
            "deliveryAddress" to deliveryAddress.trim().take(300),
            "customerLat" to customerLat.coerceIn(-90.0, 90.0),
            "customerLng" to customerLng.coerceIn(-180.0, 180.0),
            "storeId" to store.id,
            "storeOwnerId" to store.ownerId,
            "storeName" to store.nameAr.take(120),
            "storeLat" to store.latitude.coerceIn(-90.0, 90.0),
            "storeLng" to store.longitude.coerceIn(-180.0, 180.0),
            "driverId" to "",
            "deliveryType" to deliveryType.name,
            "zoneId" to (zone?.id ?: store.zoneId),
            "items" to items.take(30).map { it.toOrderMap() },
            "subtotal" to breakdown.subtotal,
            "discount" to breakdown.discount,
            "couponCode" to (coupon?.code.orEmpty().take(40)),
            "deliveryFee" to breakdown.deliveryFee,
            "commissionAmount" to breakdown.commissionAmount,
            "vendorNet" to breakdown.vendorNet,
            "driverPayout" to breakdown.driverPayout,
            "total" to breakdown.total,
            "paymentMethod" to "CASH_ON_DELIVERY",
            "paymentStatus" to PaymentStatus.PENDING.name,
            "notes" to notes.trim().take(400),
            "rejectReason" to "",
            "status" to OrderStatus.PENDING.name,
            "statusHistory" to listOf(historyEntry),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        sendNotification(
            recipientId = store.ownerId,
            role = "VENDOR",
            title = "طلب جديد! #${ref.id.take(6)}",
            body = "طلب بقيمة ${AccountingEngine.formatMoney(breakdown.total, true)} من $customerName",
            type = "NEW_ORDER",
            orderId = ref.id,
        )
        ref.id
    }

    suspend fun updateOrderStatus(
        order: MarketplaceOrder,
        newStatus: OrderStatus,
        reason: String = "",
        paymentCollected: Boolean = false,
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "orders/${order.id}") {
        val uid = requireUserId()
        val ref = db.collection("orders").document(order.id)
        val history = order.statusHistory.toMutableList()
        history.add(
            mapOf(
                "status" to newStatus.name,
                "by" to uid,
                "note" to reason.take(200),
                "at" to System.currentTimeMillis(),
            )
        )
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "statusHistory" to history.takeLast(25),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (reason.isNotBlank()) updates["rejectReason"] = reason.trim().take(300)
        if (paymentCollected) updates["paymentStatus"] = PaymentStatus.COLLECTED.name
        ref.update(updates).await()

        if (newStatus == OrderStatus.DELIVERED) {
            recordOrderLedger(order, uid)
        }
        sendNotification(
            recipientId = order.customerId,
            role = "CUSTOMER",
            title = "تحديث حالة الطلب #${order.id.take(6)}",
            body = "حالة طلبك الآن: ${newStatus.name}",
            type = "ORDER_STATUS",
            orderId = order.id,
        )
    }

    private suspend fun recordOrderLedger(order: MarketplaceOrder, recorderUid: String) {
        val ledgerRef = db.collection("ledger").document("ord_${order.id}")
        ledgerRef.set(
            mapOf(
                "orderId" to order.id,
                "storeId" to order.storeId,
                "storeOwnerId" to order.storeOwnerId,
                "driverId" to order.driverId,
                "type" to LedgerType.ORDER_SALE.name,
                "amount" to order.total,
                "grossAmount" to order.subtotal,
                "commissionAmount" to order.commissionAmount,
                "vendorNet" to order.vendorNet,
                "driverPayout" to order.driverPayout,
                "status" to "RECORDED",
                "note" to "تحصيل نقدي عند التسليم",
                "recordedBy" to recorderUid,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /**
     * Atomic transaction prevents double-assigning the same order to two drivers!
     */
    suspend fun claimOrderAsDriver(orderId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "orders/$orderId") {
            val uid = requireUserId()
            val ref = db.collection("orders").document(orderId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val status = snap.getString("status")
                val existingDriver = snap.getString("driverId").orEmpty()
                if (status != OrderStatus.WAITING_FOR_DRIVER.name || existingDriver.isNotBlank()) {
                    throw IllegalStateException("تم إسناد هذا الطلب لمندوب آخر بالفعل")
                }
                tx.update(
                    ref,
                    mapOf(
                        "driverId" to uid,
                        "status" to OrderStatus.DRIVER_ASSIGNED.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
        }

    suspend fun declineAssignedOrder(order: MarketplaceOrder, reason: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "orders/${order.id}") {
            db.collection("orders").document(order.id).update(
                mapOf(
                    "driverId" to "",
                    "status" to OrderStatus.WAITING_FOR_DRIVER.name,
                    "rejectReason" to reason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminAssignDriver(orderId: String, driverId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "orders/$orderId") {
            db.collection("orders").document(orderId).update(
                mapOf(
                    "driverId" to driverId,
                    "status" to if (driverId.isBlank()) OrderStatus.WAITING_FOR_DRIVER.name else OrderStatus.DRIVER_ASSIGNED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (driverId.isNotBlank()) {
                sendNotification(
                    recipientId = driverId,
                    role = "DRIVER",
                    title = "تم تعيين طلب جديد لك",
                    body = "الطلب #${orderId.take(6)} بانتظارك",
                    type = "DRIVER_ASSIGN",
                    orderId = orderId,
                )
            }
        }

    // --- DRIVERS ---
    suspend fun registerDriver(
        name: String,
        phone: String,
        address: String,
        vehicleType: String,
        vehiclePlate: String,
        payoutAccount: String,
        zoneId: String,
        documentUrl: String,
    ): Result<Unit> = safeWrite(OperationType.CREATE, "drivers") {
        val uid = requireUserId()
        db.collection("drivers").document(uid).set(
            mapOf(
                "userId" to uid,
                "name" to name.trim().take(100),
                "phone" to phone.trim().take(30),
                "photoUrl" to (auth.currentUser?.photoUrl?.toString().orEmpty().take(500)),
                "address" to address.trim().take(250),
                "vehicleType" to vehicleType.trim().take(40),
                "vehiclePlate" to vehiclePlate.trim().take(30),
                "documentUrl" to documentUrl.take(500),
                "payoutAccount" to payoutAccount.trim().take(120),
                "zoneId" to zoneId,
                "availabilityStatus" to DriverAvailability.OFFLINE.name,
                "approvalStatus" to ApprovalStatus.PENDING.name,
                "activeOrderCount" to 0L,
                "completedDeliveries" to 0L,
                "totalEarnings" to 0.0,
                "unsettledBalance" to 0.0,
                "ratingAvg" to 0.0,
                "ratingCount" to 0L,
                "lastLat" to 0.0,
                "lastLng" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("driver_presence").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to name.trim().take(80),
                "zoneId" to zoneId,
                "availabilityStatus" to DriverAvailability.OFFLINE.name,
                "approvalStatus" to ApprovalStatus.PENDING.name,
                "activeOrderCount" to 0L,
                "lastLat" to 0.0,
                "lastLng" to 0.0,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun updateDriverAvailability(
        availability: DriverAvailability,
        lat: Double? = null,
        lng: Double? = null,
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "drivers") {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>(
            "availabilityStatus" to availability.name,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (lat != null && lng != null) {
            updates["lastLat"] = lat.coerceIn(-90.0, 90.0)
            updates["lastLng"] = lng.coerceIn(-180.0, 180.0)
        }
        db.collection("drivers").document(uid).update(updates).await()
        db.collection("driver_presence").document(uid).update(updates).await()
    }

    // --- REVIEWS & TICKETS & NOTIFICATIONS ---
    suspend fun submitReview(
        userName: String,
        orderId: String,
        targetType: ReviewTarget,
        targetId: String,
        rating: Int,
        comment: String,
    ): Result<Unit> = safeWrite(OperationType.CREATE, "reviews") {
        val uid = requireUserId()
        db.collection("reviews").document().set(
            mapOf(
                "userId" to uid,
                "userName" to userName.trim().take(100).ifBlank { "عميل" },
                "orderId" to orderId,
                "targetType" to targetType.name,
                "targetId" to targetId,
                "rating" to rating.coerceIn(1, 5).toLong(),
                "comment" to comment.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun createTicket(
        userName: String,
        orderId: String,
        subject: String,
        message: String,
    ): Result<Unit> = safeWrite(OperationType.CREATE, "tickets") {
        val uid = requireUserId()
        db.collection("tickets").document().set(
            mapOf(
                "userId" to uid,
                "userName" to userName.trim().take(100).ifBlank { "مستخدم" },
                "orderId" to orderId,
                "subject" to subject.trim().take(150),
                "message" to message.trim().take(1000),
                "status" to TicketStatus.OPEN.name,
                "adminReply" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "notifications/$notifId") {
            db.collection("notifications").document(notifId).update(mapOf("read" to true)).await()
        }

    suspend fun sendNotification(
        recipientId: String,
        role: String,
        title: String,
        body: String,
        type: String,
        orderId: String = "",
    ) {
        if (recipientId.isBlank()) return
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to recipientId,
                    "role" to role,
                    "title" to title.take(150),
                    "body" to body.take(500),
                    "type" to type.take(60),
                    "orderId" to orderId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking notification failure should not interrupt order writes
        }
    }

    // --- ADMIN ACTIONS ---
    suspend fun adminSaveAppConfig(config: AppConfig): Result<Unit> =
        safeWrite(OperationType.WRITE, "app_config/main") {
            db.collection("app_config").document("main").set(
                mapOf(
                    "brandName" to config.brandName.trim().take(80).ifBlank { "واصل" },
                    "brandNameEn" to config.brandNameEn.trim().take(80).ifBlank { "Wasel" },
                    "logoUrl" to config.logoUrl.trim().take(500),
                    "primaryHex" to config.primaryHex.trim().take(12).ifBlank { "#E1481F" },
                    "secondaryHex" to config.secondaryHex.trim().take(12).ifBlank { "#0F8A6E" },
                    "commissionPercent" to config.commissionPercent.coerceIn(0.0, 50.0),
                    "defaultDeliveryFee" to config.defaultDeliveryFee.coerceIn(0.0, 500.0),
                    "defaultDriverPayout" to config.defaultDriverPayout.coerceIn(0.0, 500.0),
                    "cancellationPolicy" to config.cancellationPolicy.trim().take(600),
                    "workerBaseUrl" to config.workerBaseUrl.trim().take(300).ifBlank { DEFAULT_WORKER_URL },
                    "supportPhone" to config.supportPhone.trim().take(40),
                    "supportWhatsapp" to config.supportWhatsapp.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminSeedDefaultCategories(): Result<Unit> =
        safeWrite(OperationType.WRITE, "categories") {
            val batch = db.batch()
            DEFAULT_CATEGORIES.forEachIndexed { index, seed ->
                val ref = db.collection("categories").document(seed.slug)
                batch.set(
                    ref,
                    mapOf(
                        "nameAr" to seed.nameAr,
                        "nameEn" to seed.nameEn,
                        "iconKey" to seed.iconKey,
                        "sortOrder" to index.toLong(),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun adminSaveCategory(id: String, nameAr: String, nameEn: String, iconKey: String, sortOrder: Long, active: Boolean): Result<Unit> =
        safeWrite(OperationType.WRITE, "categories") {
            val docId = id.ifBlank { "cat_${System.currentTimeMillis()}" }
            db.collection("categories").document(docId).set(
                mapOf(
                    "nameAr" to nameAr.trim().take(80),
                    "nameEn" to nameEn.trim().take(80),
                    "iconKey" to iconKey.trim().take(40).ifBlank { "store" },
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminUpdateStoreStatus(
        storeId: String,
        status: StoreStatus,
        featured: Boolean,
        deliveryType: DeliveryType,
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "stores/$storeId") {
        db.collection("stores").document(storeId).update(
            mapOf(
                "status" to status.name,
                "featured" to featured,
                "deliveryType" to deliveryType.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun adminUpdateDriverApproval(driverId: String, approval: ApprovalStatus): Result<Unit> =
        safeWrite(OperationType.UPDATE, "drivers/$driverId") {
            val availability = if (approval == ApprovalStatus.SUSPENDED) DriverAvailability.SUSPENDED.name else DriverAvailability.OFFLINE.name
            db.collection("drivers").document(driverId).update(
                mapOf(
                    "approvalStatus" to approval.name,
                    "availabilityStatus" to availability,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("driver_presence").document(driverId).update(
                mapOf(
                    "approvalStatus" to approval.name,
                    "availabilityStatus" to availability,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminSettleDriverBalance(driver: DriverProfile): Result<Unit> =
        safeWrite(OperationType.WRITE, "ledger") {
            val uid = requireUserId()
            val amount = driver.unsettledBalance
            db.collection("ledger").document().set(
                mapOf(
                    "orderId" to "settlement_${System.currentTimeMillis()}",
                    "storeId" to "",
                    "storeOwnerId" to "",
                    "driverId" to driver.userId,
                    "type" to LedgerType.SETTLEMENT.name,
                    "amount" to amount,
                    "grossAmount" to 0.0,
                    "commissionAmount" to 0.0,
                    "vendorNet" to 0.0,
                    "driverPayout" to amount,
                    "status" to "SETTLED",
                    "note" to "تسوية مستحقات المندوب ${driver.name}",
                    "recordedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("drivers").document(driver.userId).update(
                mapOf("unsettledBalance" to 0.0, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminSaveCoupon(code: String, discountPercent: Double, maxDiscount: Double, minOrder: Double, active: Boolean): Result<Unit> =
        safeWrite(OperationType.WRITE, "coupons") {
            val clean = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
            require(clean.length >= 2) { "كود الكوبون غير صالح" }
            db.collection("coupons").document(clean).set(
                mapOf(
                    "code" to clean,
                    "discountPercent" to discountPercent.coerceIn(1.0, 100.0),
                    "maxDiscount" to maxDiscount.coerceAtLeast(0.0),
                    "minOrder" to minOrder.coerceAtLeast(0.0),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminSaveZone(nameAr: String, city: String, fee: Double, payout: Double, etaMinutes: Long): Result<Unit> =
        safeWrite(OperationType.WRITE, "delivery_zones") {
            db.collection("delivery_zones").document().set(
                mapOf(
                    "nameAr" to nameAr.trim().take(80),
                    "nameEn" to nameAr.trim().take(80),
                    "city" to city.trim().take(80),
                    "deliveryFee" to fee.coerceIn(0.0, 500.0),
                    "driverPayout" to payout.coerceIn(0.0, 500.0),
                    "estimatedMinutes" to etaMinutes.coerceIn(5L, 300L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminReplyTicket(ticketId: String, status: TicketStatus, reply: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "tickets/$ticketId") {
            db.collection("tickets").document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to reply.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminMarkLedgerSettled(entryId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "ledger/$entryId") {
            db.collection("ledger").document(entryId).update(
                mapOf("status" to "SETTLED", "note" to "تمت التسوية بواسطة الإدارة")
            ).await()
        }
}
