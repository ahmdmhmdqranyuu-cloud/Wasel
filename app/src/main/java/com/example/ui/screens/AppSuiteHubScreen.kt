package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GridView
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.ui.components.WaselGradientHeaderBar
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings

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
            .background(WaselBrandColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Vivid Orange Brand Hero Header matching the unified reference identity
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    WaselBrandColors.BrandOrangeBright,
                                    WaselBrandColors.BrandOrange,
                                    WaselBrandColors.BrandOrangeDeep,
                                ),
                            ),
                        ),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val swoosh = Path().apply {
                            moveTo(size.width * 0.68f, 0f)
                            quadraticTo(size.width * 0.58f, size.height * 0.65f, size.width * 0.92f, size.height)
                            lineTo(size.width, size.height)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(swoosh, color = Color.White.copy(alpha = 0.14f))
                    }
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = WaselBrandColors.BrandOrange,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isRtl) "منظومة $brandName" else "$brandName Suite",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = if (isRtl) "3 تطبيقات مترابطة بهوية موحدة" else "3 unified connected apps",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.90f),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleLang,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.20f), CircleShape)
                                    .testTag("hub_lang_button"),
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = s.switchLang, tint = Color.White)
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isRtl) "ربط لحظي نشط: العميل ← التاجر ← المندوب" else "Live sync: Customer → Merchant → Driver",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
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
                subtitle = if (isRtl) "33 قسماً تجارياً، المتاجر المتعددة، السلة، الكوبونات، وتتبع المندوب" else "33 categories, stores, cart & live map tracking",
                icon = Icons.Rounded.ShoppingBag,
                badgeText = if (isRtl) "$storesCount متاجر · $activeCustomerOrders نشط" else "$storesCount stores · $activeCustomerOrders active",
                featured = true,
                tag = "launch_customer_app",
                onClick = { onSelectMode(WaselAppMode.CUSTOMER) },
            )
        }

        // App 2: Merchant App
        item {
            SuiteAppCard(
                appTitle = if (isRtl) "2. تطبيق التاجر ($brandName شريك)" else "2. Merchant App ($brandName Partner)",
                packageLabel = "com.aistudio.wasel.merchant",
                subtitle = if (isRtl) "إدارة المنتجات، الأسعار والتوفر، الطلبات الواردة، وتحليلات المبيعات" else "Inventory, pricing, incoming orders & analytics",
                icon = Icons.Rounded.Storefront,
                badgeText = if (isRtl) "$pendingVendorOrders طلب وارد" else "$pendingVendorOrders incoming",
                featured = false,
                tag = "launch_vendor_app",
                onClick = { onSelectMode(WaselAppMode.VENDOR) },
            )
        }

        // App 3: Driver App
        item {
            SuiteAppCard(
                appTitle = if (isRtl) "3. تطبيق المندوب ($brandName كابتن)" else "3. Driver App ($brandName Captain)",
                packageLabel = "com.aistudio.wasel.driver",
                subtitle = if (isRtl) "الطلبات المتاحة، المسار والخريطة الحية، تحديث الحالة، والأرباح" else "Available tasks, live route map & earnings",
                icon = Icons.Rounded.DeliveryDining,
                badgeText = if (isRtl) "$availableDriverOrders طلب متاح" else "$availableDriverOrders available",
                featured = false,
                tag = "launch_driver_app",
                onClick = { onSelectMode(WaselAppMode.DRIVER) },
            )
        }

        // Live Order Flow Strip
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WaselBrandColors.Surface,
                shadowElevation = 5.dp,
                border = BorderStroke(1.2.dp, WaselBrandColors.Border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isRtl) "دورة الطلب المترابطة لحظياً" else "Live Connected Order Pipeline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = WaselBrandColors.Ink,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PipelineStepChip(if (isRtl) "لدى التاجر" else "Merchant", "$pendingVendorOrders", WaselBrandColors.BrandOrange, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        PipelineStepChip(if (isRtl) "متاح للمندوب" else "Ready", "$availableDriverOrders", WaselBrandColors.Teal, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        PipelineStepChip(if (isRtl) "تم التوصيل" else "Delivered", "$deliveredOrders", WaselBrandColors.Success, Modifier.weight(1f))
                    }
                }
            }
        }

        // Admin Control Hub Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF8A5A33),
                shadowElevation = 7.dp,
                border = BorderStroke(1.2.dp, Color(0xFFD9AE7E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectMode(WaselAppMode.ADMIN) }
                    .testTag("launch_admin_console"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                            text = if (isRtl) "لوحة الإدارة المركزية" else "Central Admin Console",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isRtl) "المتاجر، العمولات، المستخدمين، المندوبين، وبث الإشعارات" else "Stores, commissions, users, drivers & notifications",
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
    badgeText: String,
    featured: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WaselBrandColors.Surface,
        shadowElevation = if (featured) 8.dp else 5.dp,
        border = BorderStroke(
            width = if (featured) 1.5.dp else 1.2.dp,
            color = if (featured) WaselBrandColors.BrandOrange else WaselBrandColors.Border,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = appTitle, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(appTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = WaselBrandColors.Ink)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WaselBrandColors.Muted,
                )
                StatusPill(
                    text = badgeText,
                    containerColor = WaselBrandColors.BrandPeach,
                    contentColor = WaselBrandColors.BrandOrange,
                )
                Text(
                    text = packageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = WaselBrandColors.Muted.copy(alpha = 0.72f),
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(WaselBrandColors.BrandPeach),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = WaselBrandColors.BrandOrange,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PipelineStepChip(label: String, count: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(count, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/**
 * Shared 3D orange gradient top header displayed inside each app mode.
 * The app switcher button has been removed per user request.
 */
@Composable
fun ActiveAppSwitcherBar(
    appName: String,
    @Suppress("UNUSED_PARAMETER") accentColor: Color,
    icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") onSwitchApp: () -> Unit = {},
) {
    WaselGradientHeaderBar(
        title = appName,
        icon = icon,
        applyStatusBarsPadding = true,
        accentStart = WaselBrandColors.BrandOrangeBright,
        accentEnd = WaselBrandColors.BrandOrangeDeep,
    )
}
