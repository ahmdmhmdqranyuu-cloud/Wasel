package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselEmerald

enum class WaselAppMode {
    HUB, CUSTOMER, VENDOR, DRIVER, ADMIN
}

@Composable
fun AppSuiteHubScreen(
    brandName: String,
    storesCount: Int,
    activeCustomerOrders: Int,
    pendingVendorOrders: Int,
    availableDriverOrders: Int,
    deliveredOrders: Int,
    onSelectMode: (WaselAppMode) -> Unit,
    onToggleLang: () -> Unit,
) {
    val s = LocalAppStrings.current
    val isRtl = s.isRtl

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand Hero Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1E1A18),
                                    Color(0xFF3A251D),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isRtl) "منظومة $brandName" else "$brandName Suite",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (isRtl) "3 تطبيقات مترابطة بنظام طلبات" else "3 linked Talabat-style apps",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleLang,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.14f), CircleShape)
                                    .testTag("hub_lang_button"),
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = s.switchLang, tint = Color.White)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isRtl) "ربط لحظي نشط: الطلب ينتقل فوراً بين العميل ← البائع ← الدليفري" else "Live sync active: Customer → Vendor → Driver",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34D399),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // App 1: Customer App
        item {
            SuiteAppCard(
                appTitle = if (isRtl) "1. تطبيق العميل ($brandName)" else "1. Customer App ($brandName)",
                packageLabel = "com.aistudio.wasel.customer",
                subtitle = if (isRtl) "تصفح المتاجر المتعددة، السلة، الكوبونات، وتتبع المندوب على الخريطة التفاعلية" else "Browse stores, cart, coupons & live delivery map",
                icon = Icons.Rounded.ShoppingBag,
                accentColor = Color(0xFFE1481F),
                badgeText = if (isRtl) "$storesCount متاجر · $activeCustomerOrders نشط" else "$storesCount stores · $activeCustomerOrders active",
                tag = "launch_customer_app",
                onClick = { onSelectMode(WaselAppMode.CUSTOMER) },
            )
        }

        // App 2: Vendor App
        item {
            SuiteAppCard(
                appTitle = if (isRtl) "2. تطبيق البائع ($brandName شريك)" else "2. Vendor App ($brandName Partner)",
                packageLabel = "com.aistudio.wasel.vendor",
                subtitle = if (isRtl) "إدارة المنتجات، تعديل الأسعار والتوفر، متابعة وقبول الطلبات الواردة، والأرباح" else "Products, price editor, incoming orders & net sales",
                icon = Icons.Rounded.Storefront,
                accentColor = Color(0xFF1D4ED8),
                badgeText = if (isRtl) "$pendingVendorOrders طلب وارد" else "$pendingVendorOrders incoming",
                tag = "launch_vendor_app",
                onClick = { onSelectMode(WaselAppMode.VENDOR) },
            )
        }

        // App 3: Driver App
        item {
            SuiteAppCard(
                appTitle = if (isRtl) "3. تطبيق الدليفري ($brandName كابتن)" else "3. Driver App ($brandName Captain)",
                packageLabel = "com.aistudio.wasel.driver",
                subtitle = if (isRtl) "استلام الطلبات المتاحة، الخريطة التفاعلية، تحديث الحالة إلى تم التوصيل، والأرباح" else "Claim orders, live map route & mark delivered",
                icon = Icons.Rounded.DeliveryDining,
                accentColor = WaselEmerald,
                badgeText = if (isRtl) "$availableDriverOrders طلب متاح" else "$availableDriverOrders available",
                tag = "launch_driver_app",
                onClick = { onSelectMode(WaselAppMode.DRIVER) },
            )
        }

        // Live Order Flow Strip
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isRtl) "دورة الطلب المترابطة لحظياً" else "Live Connected Order Pipeline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PipelineStepChip(if (isRtl) "البائع" else "Vendor", "$pendingVendorOrders", Color(0xFF1D4ED8), Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        PipelineStepChip(if (isRtl) "متاح للدليفري" else "Ready", "$availableDriverOrders", Color(0xFFE1481F), Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        PipelineStepChip(if (isRtl) "تم التوصيل" else "Delivered", "$deliveredOrders", WaselEmerald, Modifier.weight(1f))
                    }
                }
            }
        }

        // Admin Control Hub Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1E1A18),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectMode(WaselAppMode.ADMIN) }
                    .testTag("launch_admin_console"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isRtl) "لوحة الإدارة المركزية (ربط التطبيقات)" else "Central Admin Console",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isRtl) "المتاجر، العمولات، المستخدمين، السائقين، وبث إشعارات FCM" else "Stores, commissions, users, drivers & FCM alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun SuiteAppCard(
    appTitle: String,
    packageLabel: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = appTitle, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(appTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        text = badgeText,
                        containerColor = accentColor.copy(alpha = 0.12f),
                        contentColor = accentColor,
                    )
                }
                Text(
                    text = packageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = accentColor,
            )
        }
    }
}

@Composable
private fun PipelineStepChip(label: String, count: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(count, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

/**
 * Slim top bar displayed inside each separated app mode (Customer / Vendor / Driver)
 * so the user immediately sees which app they are in and can jump back to the 3-App Hub.
 */
@Composable
fun ActiveAppSwitcherBar(
    appName: String,
    accentColor: Color,
    icon: ImageVector,
    onSwitchApp: () -> Unit,
) {
    val s = LocalAppStrings.current
    Surface(
        color = accentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                    text = appName,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Surface(
                onClick = onSwitchApp,
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.height(48.dp).testTag("switch_app_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (s.isRtl) "تبديل التطبيق" else "Switch App",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
