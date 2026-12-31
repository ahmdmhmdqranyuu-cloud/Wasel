package com.example.ui.strings

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.OrderStatus

@Immutable
data class AppStrings(
    val isRtl: Boolean,
    val navHome: String,
    val navCategories: String,
    val navSearch: String,
    val navOrders: String,
    val navAccount: String,
    val navVendor: String,
    val navDriver: String,
    val searchHint: String,
    val deliverTo: String,
    val selectAddress: String,
    val featuredStores: String,
    val nearbyStores: String,
    val bestsellers: String,
    val todayDeals: String,
    val allCategories: String,
    val openNow: String,
    val closed: String,
    val minOrder: String,
    val deliveryFee: String,
    val minutes: String,
    val addToCart: String,
    val cart: String,
    val emptyCart: String,
    val couponHint: String,
    val applyCoupon: String,
    val subtotal: String,
    val discount: String,
    val total: String,
    val placeOrderCod: String,
    val cashOnDelivery: String,
    val orderNotes: String,
    val activeOrders: String,
    val pastOrders: String,
    val noOrdersYet: String,
    val reorder: String,
    val cancelOrder: String,
    val rateOrder: String,
    val vendorPortal: String,
    val driverPortal: String,
    val adminPortal: String,
    val signInWithGoogle: String,
    val signOut: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val switchLang: String,
    val favorites: String,
    val addresses: String,
    val notifications: String,
    val support: String,
    val save: String,
    val uploadPhoto: String,
    val useCurrentLocation: String,
    val openNavigation: String,
    val noStoresTitle: String,
    val noStoresSubtitle: String,
) {
    fun statusLabel(status: OrderStatus): String = if (isRtl) {
        when (status) {
            OrderStatus.PENDING -> "بانتظار قبول المتجر"
            OrderStatus.ACCEPTED -> "تم قبول الطلب"
            OrderStatus.PREPARING -> "جاري التجهيز"
            OrderStatus.READY -> "جاهز للاستلام"
            OrderStatus.WAITING_FOR_DRIVER -> "بانتظار مندوب"
            OrderStatus.DRIVER_ASSIGNED -> "تم تعيين المندوب"
            OrderStatus.PICKED_UP -> "تم استلام الطلب"
            OrderStatus.ON_THE_WAY -> "المندوب في الطريق"
            OrderStatus.DELIVERED -> "تم التوصيل"
            OrderStatus.CANCELLED -> "ملغي"
            OrderStatus.FAILED -> "تعذر التسليم"
        }
    } else {
        when (status) {
            OrderStatus.PENDING -> "Pending Store"
            OrderStatus.ACCEPTED -> "Accepted"
            OrderStatus.PREPARING -> "Preparing"
            OrderStatus.READY -> "Ready"
            OrderStatus.WAITING_FOR_DRIVER -> "Finding Driver"
            OrderStatus.DRIVER_ASSIGNED -> "Driver Assigned"
            OrderStatus.PICKED_UP -> "Picked Up"
            OrderStatus.ON_THE_WAY -> "On The Way"
            OrderStatus.DELIVERED -> "Delivered"
            OrderStatus.CANCELLED -> "Cancelled"
            OrderStatus.FAILED -> "Failed"
        }
    }
}

val ArabicStrings = AppStrings(
    isRtl = true,
    navHome = "الرئيسية",
    navCategories = "الأقسام",
    navSearch = "البحث",
    navOrders = "الطلبات",
    navAccount = "حسابي",
    navVendor = "البائع",
    navDriver = "الدليفري",
    searchHint = "ابحث عن مطعم، متجر، أو منتج...",
    deliverTo = "التوصيل إلى",
    selectAddress = "حدد عنوانك",
    featuredStores = "المتاجر المميزة",
    nearbyStores = "متاجر مفتوحة قريبة",
    bestsellers = "الأكثر مبيعاً",
    todayDeals = "عروض اليوم",
    allCategories = "الأقسام التجارية",
    openNow = "مفتوح",
    closed = "مغلق",
    minOrder = "الحد الأدنى",
    deliveryFee = "التوصيل",
    minutes = "دقيقة",
    addToCart = "أضف للسلة",
    cart = "سلة التسوق",
    emptyCart = "سلتك فارغة حالياً — أضف منتجات من المتاجر",
    couponHint = "كود الخصم",
    applyCoupon = "تطبيق",
    subtotal = "إجمالي المنتجات",
    discount = "الخصم",
    total = "الإجمالي النهائي",
    placeOrderCod = "تأكيد الطلب (دفع عند الاستلام)",
    cashOnDelivery = "نقداً عند الاستلام",
    orderNotes = "ملاحظات للمتجر أو المندوب",
    activeOrders = "الطلبات الحالية",
    pastOrders = "الطلبات السابقة",
    noOrdersYet = "لا توجد طلبات حتى الآن",
    reorder = "إعادة الطلب",
    cancelOrder = "إلغاء الطلب",
    rateOrder = "تقييم الطلب",
    vendorPortal = "لوحة صاحب المتجر",
    driverPortal = "واجهة المندوب",
    adminPortal = "لوحة الإدارة",
    signInWithGoogle = "المتابعة باستخدام Google",
    signOut = "تسجيل الخروج",
    welcomeTitle = "كل متاجر مدينتك عند باب بيتك",
    welcomeSubtitle = "اطلب من المطاعم، السوبر ماركت، الصيدليات، والمتاجر المتنوعة وتتبع مندوبك لحظة بلحظة.",
    switchLang = "English",
    favorites = "المفضلة",
    addresses = "العناوين المحفوظة",
    notifications = "الإشعارات",
    support = "الشكاوى والدعم",
    save = "حفظ",
    uploadPhoto = "رفع صورة",
    useCurrentLocation = "تحديد موقعي الحالي",
    openNavigation = "فتح الملاحة",
    noStoresTitle = "لا توجد متاجر معتمدة بعد",
    noStoresSubtitle = "سجّل متجرك من حسابي ثم اعتمده من لوحة الإدارة ليظهر هنا فوراً.",
)

val EnglishStrings = AppStrings(
    isRtl = false,
    navHome = "Home",
    navCategories = "Categories",
    navSearch = "Search",
    navOrders = "Orders",
    navAccount = "Account",
    navVendor = "Vendor",
    navDriver = "Delivery",
    searchHint = "Search stores, restaurants, products...",
    deliverTo = "Deliver to",
    selectAddress = "Set address",
    featuredStores = "Featured Stores",
    nearbyStores = "Open Nearby Stores",
    bestsellers = "Bestsellers",
    todayDeals = "Today's Deals",
    allCategories = "Categories",
    openNow = "Open",
    closed = "Closed",
    minOrder = "Min order",
    deliveryFee = "Delivery",
    minutes = "min",
    addToCart = "Add to Cart",
    cart = "Shopping Cart",
    emptyCart = "Your cart is empty — add items from any store",
    couponHint = "Coupon code",
    applyCoupon = "Apply",
    subtotal = "Subtotal",
    discount = "Discount",
    total = "Total",
    placeOrderCod = "Place Order (Cash on Delivery)",
    cashOnDelivery = "Cash on Delivery",
    orderNotes = "Order notes",
    activeOrders = "Active Orders",
    pastOrders = "Past Orders",
    noOrdersYet = "No orders yet",
    reorder = "Reorder",
    cancelOrder = "Cancel Order",
    rateOrder = "Rate Order",
    vendorPortal = "Vendor Portal",
    driverPortal = "Driver App",
    adminPortal = "Admin Console",
    signInWithGoogle = "Continue with Google",
    signOut = "Sign Out",
    welcomeTitle = "Your city's marketplace, delivered fast",
    welcomeSubtitle = "Order from restaurants, supermarkets, pharmacies, and retail stores with live delivery tracking.",
    switchLang = "العربية",
    favorites = "Favorites",
    addresses = "Saved Addresses",
    notifications = "Notifications",
    support = "Support & Tickets",
    save = "Save",
    uploadPhoto = "Upload Photo",
    useCurrentLocation = "Use Current GPS",
    openNavigation = "Navigate",
    noStoresTitle = "No approved stores yet",
    noStoresSubtitle = "Register a store from Account and approve it in Admin Console to go live.",
)

val LocalAppStrings = staticCompositionLocalOf { ArabicStrings }
