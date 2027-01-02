package com.aistudio.wasel.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.model.AdminDriverDto
import com.aistudio.wasel.core.model.AdminStoreDto
import com.aistudio.wasel.core.model.AdminUserDto
import com.aistudio.wasel.core.ui.components.BackendNotConfiguredBanner
import com.aistudio.wasel.core.ui.components.EmptyStateCard
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.components.MetricCard
import com.aistudio.wasel.core.ui.components.StatusPill
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.util.GeoUtils

@Composable
fun AdminLoginScreen(
    isConfigured: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(WaselBrandColors.AdminPrimary, Color(0xFF6366F1))),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "لوحة الإدارة",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp),
                )
            }
            Text("واصل إدارة", style = MaterialTheme.typography.headlineSmall)
            Text(
                "لوحة تحكم المدير لإدارة المتاجر والمندوبين والعمولات والإعدادات العامة",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isConfigured) {
                BackendNotConfiguredBanner()
            }
            errorMessage?.let { ErrorBanner(it, onDismiss = onClearError) }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني للمدير") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_email_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "إظهار أو إخفاء كلمة المرور",
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_password_input"),
            )
            Button(
                onClick = { onLogin(email.trim(), password) },
                enabled = isConfigured && !isLoading && email.isNotBlank() && password.length >= 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_login_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("دخول إلى لوحة الإدارة")
                }
            }
        }
    }
}

@Composable
fun AdminOverviewTab(
    state: AdminUiState,
    onSettleLedger: (String) -> Unit,
    onUpdatePayout: (String, String) -> Unit = { _, _ -> },
) {
    val ov = state.overview
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                color = WaselBrandColors.AdminPrimary,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("ملخص أداء منصة ${state.settings.brandName}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        "العمولة الافتراضية: ${state.settings.defaultCommissionPercent}% • رسوم التوصيل: ${GeoUtils.formatCurrency(state.settings.defaultDeliveryFee)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("المبيعات", GeoUtils.formatCurrency(ov.financial.gross), WaselBrandColors.AdminPrimary, modifier = Modifier.weight(1f))
                MetricCard("عمولات المنصة", GeoUtils.formatCurrency(ov.financial.commission), WaselBrandColors.Success, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("المتاجر", "${ov.stores} (${ov.pendingStores} انتظار)", WaselBrandColors.MerchantPrimary, modifier = Modifier.weight(1f))
                MetricCard("السائقين", "${ov.drivers} (${ov.pendingDrivers} انتظار)", WaselBrandColors.DriverPrimary, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("المستخدمين", "${ov.users}", modifier = Modifier.weight(1f))
                MetricCard("الطلبات النشطة", "${ov.activeOrders}", WaselBrandColors.Warning, modifier = Modifier.weight(1f))
            }
        }
        if (state.payouts.isNotEmpty()) {
            item {
                Text("طلبات سحب أرباح المندوبين (${state.payouts.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(state.payouts, key = { "payout_${it.id}" }) { payout ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(payout.driverName.ifBlank { "مندوب #${payout.driverId.takeLast(5)}" }, style = MaterialTheme.typography.labelLarge)
                                Text(payout.payoutAccount, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            AdminBadge(
                                label = GeoUtils.payoutStatusLabelAr(payout.status),
                                color = when (payout.status) {
                                    "PAID" -> WaselBrandColors.Success
                                    "REJECTED" -> WaselBrandColors.Danger
                                    else -> WaselBrandColors.Warning
                                },
                            )
                        }
                        Text(
                            "المبلغ المطلوب: ${GeoUtils.formatCurrency(payout.amount)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WaselBrandColors.AdminPrimary,
                        )
                        if (payout.status in setOf("PENDING", "APPROVED")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (payout.status == "PENDING") {
                                    OutlinedButton(
                                        onClick = { onUpdatePayout(payout.id, "APPROVED") },
                                        modifier = Modifier.weight(1f).testTag("approve_payout_${payout.id}"),
                                    ) { Text("اعتماد") }
                                }
                                Button(
                                    onClick = { onUpdatePayout(payout.id, "PAID") },
                                    modifier = Modifier.weight(1f).testTag("pay_payout_${payout.id}"),
                                ) { Text("تم التحويل") }
                                OutlinedButton(
                                    onClick = { onUpdatePayout(payout.id, "REJECTED") },
                                    modifier = Modifier.weight(0.8f).testTag("reject_payout_${payout.id}"),
                                ) { Text("رفض") }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("السجل المالي والعمولات (${state.ledger.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (state.ledger.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد قيود مالية بعد",
                    subtitle = "ستظهر عمولات الطلبات المسلمة وحسابات المتاجر والمندوبين هنا تلقائياً.",
                    icon = Icons.Rounded.Percent,
                )
            }
        } else {
            items(state.ledger, key = { it.id }) { entry ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("طلب #${entry.orderId}", style = MaterialTheme.typography.labelLarge)
                            AdminBadge(
                                label = if (entry.status == "SETTLED") "مسوّى" else "مسجّل",
                                color = if (entry.status == "SETTLED") WaselBrandColors.Success else WaselBrandColors.Warning,
                            )
                        }
                        Text(
                            "المبيعات: ${GeoUtils.formatCurrency(entry.grossAmount)} • عمولة: ${GeoUtils.formatCurrency(entry.commissionAmount)} • صافي متجر: ${GeoUtils.formatCurrency(entry.vendorNet)} • مندوب: ${GeoUtils.formatCurrency(entry.driverPayout)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entry.status != "SETTLED") {
                            OutlinedButton(
                                onClick = { onSettleLedger(entry.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settle_ledger_${entry.id}"),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "تسوية القيد")
                                Text("  تسوية القيد المالي")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMerchantsTab(
    stores: List<AdminStoreDto>,
    defaultCommission: Double,
    onUpdateStatus: (String, String) -> Unit,
    onToggleFeatured: (String, Boolean) -> Unit,
    onUpdateCommission: (String, Double) -> Unit,
) {
    var filter by remember { mutableStateOf("ALL") }
    var editingStore by remember { mutableStateOf<AdminStoreDto?>(null) }

    val filtered = remember(stores, filter) {
        if (filter == "ALL") stores else stores.filter { it.status == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("ALL" to "الكل", "PENDING" to "بانتظار الاعتماد", "APPROVED" to "معتمد", "SUSPENDED" to "موقوف").forEach { (key, label) ->
                    FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد متاجر مطابقة",
                    subtitle = "عندما يسجل التجار متاجر جديدة ستظهر هنا للمراجعة والاعتماد وتحديد العمولة.",
                    icon = Icons.Rounded.Storefront,
                )
            }
        } else {
            items(filtered, key = { it.id }) { store ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(store.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${store.ownerName} • ${store.address}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onToggleFeatured(store.id, !store.isFeatured) },
                                modifier = Modifier.testTag("feature_store_${store.id}"),
                            ) {
                                Icon(
                                    imageVector = if (store.isFeatured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "تمييز المتجر",
                                    tint = if (store.isFeatured) WaselBrandColors.Warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(status = store.status)
                            Text(
                                text = if (store.commissionPercent >= 0) "عمولة خاصة: ${store.commissionPercent}%" else "عمولة افتراضية: $defaultCommission%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (store.status != "APPROVED") {
                                Button(
                                    onClick = { onUpdateStatus(store.id, "APPROVED") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_store_${store.id}"),
                                ) { Text("اعتماد") }
                            }
                            if (store.status != "SUSPENDED") {
                                OutlinedButton(
                                    onClick = { onUpdateStatus(store.id, "SUSPENDED") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WaselBrandColors.Danger),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("suspend_store_${store.id}"),
                                ) { Text("إيقاف") }
                            }
                            OutlinedButton(
                                onClick = { editingStore = store },
                                modifier = Modifier.weight(1f),
                            ) { Text("العمولة") }
                        }
                    }
                }
            }
        }
    }

    editingStore?.let { st ->
        var value by remember(st.id) { mutableStateOf(if (st.commissionPercent >= 0) st.commissionPercent.toString() else "-1") }
        AlertDialog(
            onDismissRequest = { editingStore = null },
            title = { Text("عمولة ${st.nameAr}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل نسبة مئوية (0-100) أو -1 لاستخدام العمولة الافتراضية للمنصة.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("النسبة %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = value.toDoubleOrNull()
                    if (parsed != null && (parsed == -1.0 || (parsed >= 0.0 && parsed <= 100.0))) {
                        onUpdateCommission(st.id, parsed)
                        editingStore = null
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingStore = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun AdminDriversAndUsersTab(
    drivers: List<AdminDriverDto>,
    users: List<AdminUserDto>,
    currentAdminId: String,
    onUpdateDriverStatus: (String, String) -> Unit,
    onToggleUserSuspended: (String, Boolean) -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("المندوبون (${drivers.size})") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("المستخدمون (${users.size})") })
            }
        }
        if (mode == 0) {
            if (drivers.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "لا يوجد مندوبون مسجلون",
                        subtitle = "عند تسجيل المناديب من تطبيق واصل كابتن سيظهرون هنا للاعتماد والمتابعة.",
                        icon = Icons.Rounded.DeliveryDining,
                    )
                }
            } else {
                items(drivers, key = { it.userId }) { d ->
                    Card(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${d.vehicleType} • ${d.vehiclePlate.ifBlank { "بدون لوحة" }} • ${d.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(status = d.approvalStatus)
                            }
                            Text(
                                "التوصيلات: ${d.completedDeliveries} • الأرباح: ${GeoUtils.formatCurrency(d.totalEarnings)} • غير مسوّى: ${GeoUtils.formatCurrency(d.unsettledBalance)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (d.approvalStatus != "APPROVED") {
                                    Button(
                                        onClick = { onUpdateDriverStatus(d.userId, "APPROVED") },
                                        modifier = Modifier.weight(1f).testTag("approve_driver_${d.userId}"),
                                    ) { Text("اعتماد") }
                                }
                                if (d.approvalStatus != "SUSPENDED") {
                                    OutlinedButton(
                                        onClick = { onUpdateDriverStatus(d.userId, "SUSPENDED") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WaselBrandColors.Danger),
                                        modifier = Modifier.weight(1f).testTag("suspend_driver_${d.userId}"),
                                    ) { Text("إيقاف") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(users, key = { it.id }) { u ->
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(u.name, style = MaterialTheme.typography.titleSmall)
                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminBadge(label = u.role, color = WaselBrandColors.AdminPrimary)
                                if (u.isSuspended) AdminBadge(label = "موقوف", color = WaselBrandColors.Danger)
                            }
                        }
                        if (u.id != currentAdminId) {
                            OutlinedButton(
                                onClick = { onToggleUserSuspended(u.id, !u.isSuspended) },
                                colors = if (!u.isSuspended) ButtonDefaults.outlinedButtonColors(contentColor = WaselBrandColors.Danger) else ButtonDefaults.outlinedButtonColors(),
                                modifier = Modifier.testTag("toggle_user_${u.id}"),
                            ) {
                                Icon(if (u.isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block, contentDescription = null)
                                Text(if (u.isSuspended) " تفعيل" else " إيقاف")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

