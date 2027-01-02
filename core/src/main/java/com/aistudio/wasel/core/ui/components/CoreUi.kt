package com.aistudio.wasel.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.wasel.core.model.OrderHistoryDto
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

@Composable
fun BackendNotConfiguredBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("backend_not_configured_banner"),
        color = Color(0xFFFFF4E5),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = "غير متصل",
                tint = WaselBrandColors.Warning,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "السيرفر المركزي غير مهيأ بعد",
                    style = MaterialTheme.typography.labelLarge,
                    color = WaselBrandColors.Warning,
                )
                Text(
                    text = "انشر Cloudflare Worker ثم أضف الرابط في API_BASE_URL داخل إعدادات Secrets وأعد البناء.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaselBrandColors.Ink,
                )
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_banner"),
        color = Color(0xFFFEECEC),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, WaselBrandColors.Danger.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "تنبيه خطأ",
                tint = WaselBrandColors.Danger,
            )
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = WaselBrandColors.Danger,
            )
            if (onDismiss != null) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_error_button"),
                ) {
                    Text("إغلاق")
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    modifier: Modifier = Modifier,
) {
    Wasel3DCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val upper = status.uppercase()
    val (bg, fg) = when (upper) {
        "DELIVERED", "APPROVED" -> Color(0xFFE7F7ED) to WaselBrandColors.Success
        "CANCELLED", "SUSPENDED" -> Color(0xFFFEECEC) to WaselBrandColors.Danger
        "ON_THE_WAY", "PICKED_UP", "DRIVER_ASSIGNED" -> Color(0xFFE6F1FE) to Color(0xFF1D4ED8)
        "WAITING_FOR_DRIVER", "READY", "PREPARING" -> Color(0xFFFFF4E5) to WaselBrandColors.Warning
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = if (upper in setOf("APPROVED", "SUSPENDED")) GeoUtils.approvalLabelAr(upper) else GeoUtils.statusLabelAr(upper),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun RoleAuthScreen(
    appTitle: String,
    appSubtitle: String,
    role: String,
    icon: ImageVector,
    isConfigured: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (
        name: String,
        email: String,
        phone: String,
        password: String,
        vehicleType: String?,
        vehiclePlate: String?,
        payoutAccount: String?,
    ) -> Unit,
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("MOTORCYCLE") }
    var vehiclePlate by remember { mutableStateOf("") }
    var payoutAccount by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Wasel3DIconBadge(
                icon = icon,
                contentDescription = appTitle,
                accentColor = MaterialTheme.colorScheme.primary,
                size = 76.dp,
                iconSize = 40.dp,
            )

            Text(appTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                appSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!isConfigured) {
                BackendNotConfiguredBanner()
            }

            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage, onDismiss = onClearError)
            }

            Wasel3DCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isRegisterMode) "إنشاء حساب جديد" else "تسجيل الدخول",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input"),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("رقم الهاتف") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_phone_input"),
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("auth_toggle_password"),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "إظهار أو إخفاء كلمة المرور",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                    )

                    if (isRegisterMode && role == "DRIVER") {
                        OutlinedTextField(
                            value = vehicleType,
                            onValueChange = { vehicleType = it },
                            label = { Text("نوع المركبة (MOTORCYCLE / CAR / BICYCLE)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_vehicle_type_input"),
                        )
                        OutlinedTextField(
                            value = vehiclePlate,
                            onValueChange = { vehiclePlate = it },
                            label = { Text("رقم اللوحة") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_vehicle_plate_input"),
                        )
                        OutlinedTextField(
                            value = payoutAccount,
                            onValueChange = { payoutAccount = it },
                            label = { Text("حساب صرف الأرباح (محفظة / بنك)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_payout_input"),
                        )
                    }

                    Button(
                        onClick = {
                            if (isRegisterMode) {
                                onRegister(
                                    name.trim(),
                                    email.trim(),
                                    phone.trim(),
                                    password,
                                    if (role == "DRIVER") vehicleType.trim() else null,
                                    if (role == "DRIVER") vehiclePlate.trim() else null,
                                    if (role == "DRIVER") payoutAccount.trim() else null,
                                )
                            } else {
                                onLogin(email.trim(), password)
                            }
                        },
                        enabled = !isLoading && isConfigured,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_submit_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Text(if (isRegisterMode) "إنشاء الحساب" else "دخول")
                        }
                    }

                    TextButton(
                        onClick = {
                            onClearError()
                            isRegisterMode = !isRegisterMode
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("auth_switch_mode_button"),
                    ) {
                        Text(
                            if (isRegisterMode) "لديك حساب بالفعل؟ تسجيل الدخول" else "حساب جديد؟ سجّل الآن",
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveTrackingMapCard(
    storeLat: Double,
    storeLng: Double,
    customerLat: Double,
    customerLng: Double,
    driverLat: Double,
    driverLng: Double,
    storeLabel: String,
    customerLabel: String,
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableIntStateOf(14) }
    var mapLayer by remember { mutableIntStateOf(0) } // 0 قياسي, 1 تضاريس, 2 خفيف
    val hasDriver = GeoUtils.hasValidCoord(driverLat, driverLng)
    val hasStore = GeoUtils.hasValidCoord(storeLat, storeLng)
    val hasCustomer = GeoUtils.hasValidCoord(customerLat, customerLng)

    val centerLat = when {
        hasDriver -> driverLat
        hasStore && hasCustomer -> (storeLat + customerLat) / 2.0
        hasStore -> storeLat
        hasCustomer -> customerLat
        else -> 30.0444
    }
    val centerLng = when {
        hasDriver -> driverLng
        hasStore && hasCustomer -> (storeLng + customerLng) / 2.0
        hasStore -> storeLng
        hasCustomer -> customerLng
        else -> 31.2357
    }

    val n = (1 shl zoom).toDouble()
    val tileX = floor((centerLng + 180.0) / 360.0 * n).toInt().coerceIn(0, (1 shl zoom) - 1)
    val latRad = Math.toRadians(centerLat.coerceIn(-85.0, 85.0))
    val tileY = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
        .coerceIn(0, (1 shl zoom) - 1)
    val tileUrl = when (mapLayer) {
        1 -> "https://tile.opentopomap.org/$zoom/$tileX/$tileY.png"
        2 -> "https://basemaps.cartocdn.com/light_all/$zoom/$tileX/$tileY.png"
        else -> "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"
    }
    val layerLabel = when (mapLayer) {
        1 -> "تضاريس"
        2 -> "خفيف"
        else -> "قياسي"
    }

    val distKm = when {
        hasDriver && hasCustomer -> GeoUtils.distanceKm(driverLat, driverLng, customerLat, customerLng)
        hasStore && hasCustomer -> GeoUtils.distanceKm(storeLat, storeLng, customerLat, customerLng)
        else -> 0.0
    }
    val etaMin = GeoUtils.estimateEtaMinutes(distKm)

    val pulseTransition = rememberInfiniteTransition(label = "driverPulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 12f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
        label = "pulseRadius",
    )

    Wasel3DCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 6.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = tileUrl,
                    contentDescription = "خريطة تتبع الطلب",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val storePt = Offset(size.width * 0.22f, size.height * 0.65f)
                    val custPt = Offset(size.width * 0.78f, size.height * 0.30f)
                    val drvPt = if (hasDriver) Offset(size.width * 0.50f, size.height * 0.47f) else storePt

                    drawLine(
                        color = WaselBrandColors.BrandOrange,
                        start = storePt,
                        end = custPt,
                        strokeWidth = 7f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                    )
                    drawCircle(color = WaselBrandColors.BrandOrange, radius = 14f, center = storePt)
                    drawCircle(color = Color.White, radius = 6f, center = storePt)

                    drawCircle(color = WaselBrandColors.Danger, radius = 14f, center = custPt)
                    drawCircle(color = Color.White, radius = 6f, center = custPt)

                    if (hasDriver) {
                        drawCircle(
                            color = WaselBrandColors.Teal.copy(alpha = 0.28f),
                            radius = pulseRadius,
                            center = drvPt,
                        )
                        drawCircle(color = WaselBrandColors.Teal, radius = 15f, center = drvPt)
                        drawCircle(color = Color.White, radius = 6f, center = drvPt)
                    }
                }

                // Layer switcher pill
                Surface(
                    onClick = { mapLayer = (mapLayer + 1) % 3 },
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .testTag("map_layer_switch_button"),
                ) {
                    Text(
                        text = "طبقة: $layerLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { zoom = 14 },
                        modifier = Modifier.testTag("map_recenter_button"),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "توسيط الخريطة")
                    }
                    FilledTonalIconButton(
                        onClick = { zoom = (zoom + 1).coerceAtMost(18) },
                        modifier = Modifier.testTag("map_zoom_in_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "تكبير الخريطة")
                    }
                    FilledTonalIconButton(
                        onClick = { zoom = (zoom - 1).coerceAtLeast(10) },
                        modifier = Modifier.testTag("map_zoom_out_button"),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "تصغير الخريطة")
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = "المسافة",
                            tint = WaselBrandColors.BrandOrange,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (distKm > 0.0) {
                                String.format(java.util.Locale.US, "%.1f كم • حوالي %d د", distKm, etaMin)
                            } else {
                                "بانتظار إحداثيات GPS حية"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "المتجر: $storeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = WaselBrandColors.BrandOrange,
                )
                Text(
                    text = "الوجهة: $customerLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = WaselBrandColors.Danger,
                )
            }
        }
    }
}

@Composable
fun OrderTimeline(history: List<OrderHistoryDto>, modifier: Modifier = Modifier) {
    if (history.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        history.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = item.status,
                    tint = WaselBrandColors.Success,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = GeoUtils.statusLabelAr(item.status),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (item.note.isNotBlank()) {
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Wasel3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
            )
        }
    }
}
