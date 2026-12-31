# ربط التطبيقات الثلاثة (واصل — منظومة طلبات)

تم فصل التطبيق إلى **3 تجارب مستقلة تماماً** داخل هذا المشروع (بأيقونات وألوان وشريط تنقل منفصل لكل تطبيق) مع **لوحة إدارة مركزية** ومزامنة لحظية، لأن بيئة البناء تُخرج ملف APK واحد لكل مشروع.

## كيف تفصلهم إلى 3 ملفات APK مستقلة على Google Play / GitHub؟

اربط التطبيقات الثلاثة **بنفس مشروع Firebase** و**نفس قاعدة بيانات Firestore** الحالية:

- **Firebase Project ID:** `gen-lang-client-0268568497`
- **Firestore Database ID:** `ai-studio-android-92355af6-a6ee-4019-a9af-2f15b64303b6`
- **Security Rules:** ملف `/firestore.rules` (مرفوع ومفعّل بالفعل)

### التطبيقات الثلاثة المقترحة (Package IDs):

1. **تطبيق العميل (`com.aistudio.wasel.customer`)**
   - الشاشات: `CustomerHomeScreen`, `CategoriesScreen`, `SearchScreen`, `StoreDetailScreen`, `ProductDetailScreen`, `CartScreen`, `OrdersScreen`, `OrderTrackingMapScreen`, `AccountScreen`
   - قناة FCM: `wasel_customers`

2. **تطبيق البائع (`com.aistudio.wasel.vendor`)**
   - الشاشات: `VendorDashboardScreen` (إدارة المنتجات، تعديل الأسعار، قبول وتجهيز الطلبات الواردة، إرسال للدليفري، التقارير)
   - قناة FCM: `wasel_vendors`

3. **تطبيق الدليفري (`com.aistudio.wasel.driver`)**
   - الشاشات: `DriverDashboardScreen` + `OrderTrackingMapScreen` (متاح/غير متاح، قبول الطلبات، خط السير الحي، تحديث الحالة إلى `تم التوصيل`، الأرباح)
   - قناة FCM: `wasel_drivers`

### كيف يتم الربط بين التطبيقات الثلاثة؟

1. أضف الـ 3 `package_name` في نفس مشروع Firebase من Firebase Console وحمّل ملف `google-services.json` واحد لكل تطبيق (بأرقام SHA-1 الخاصة به).
2. استخدم نفس ملفات `app/src/main/java/com/example/data/` (`Models.kt`, `MarketplaceRepository.kt`, `AccountingEngine.kt`, `DispatchEngine.kt`, `WorkerImageUploader.kt`) و`notifications/` (`NotificationHelper.kt`, `WaselFirebaseMessagingService.kt`) في الثلاث تطبيقات.
3. شغّل Google Sign-In من `AuthScreen.kt` + `MarketplaceRepository.kt` لتفعيل المزامنة السحابية الحقيقية بين الهواتف المختلفة.
4. دورة الطلب عبر Firestore:
   - العميل يضيف طلباً في `orders` (`status = PENDING`) ← ينبّه البائع عبر `wasel_vendors`.
   - البائع يقبل ويجهز ثم يغيّر الحالة إلى `WAITING_FOR_DRIVER` ← ينبّه السائقين عبر `wasel_drivers`.
   - السائق يقبل الطلب (`DRIVER_ASSIGNED`) ويحدّث `driverLat`/`driverLng` والحالة (`PICKED_UP` → `ON_THE_WAY` → `DELIVERED`) ← يتتبع العميل لحظياً على الخريطة ويتلقى الإشعارات عبر `wasel_customers`.
