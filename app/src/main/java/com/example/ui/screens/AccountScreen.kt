package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.DeliveryZone
import com.example.data.LocationHelper
import com.example.data.SavedAddress
import com.example.data.Store
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselEmerald
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    profile: UserProfile?,
    userEmail: String,
    isAdmin: Boolean,
    favoriteStores: List<Store>,
    zones: List<DeliveryZone>,
    unreadNotifs: Int,
    onToggleLang: () -> Unit,
    onOpenVendor: () -> Unit,
    onOpenDriver: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onUpdateProfile: (name: String, phone: String) -> Unit,
    onSaveAddress: (SavedAddress) -> Unit,
    onSelectAddress: (SavedAddress) -> Unit,
    onSignOut: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddAddress by remember { mutableStateOf(false) }
    val savedAddresses = profile?.parsedAddresses().orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(s.navAccount, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 7.dp,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(profile?.name?.ifBlank { userEmail } ?: userEmail, style = MaterialTheme.typography.titleLarge)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(profile?.phone.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    TextButton(onClick = { showEditProfile = true }) { Text(if (s.isRtl) "تعديل" else "Edit") }
                }
            }
        }

        // Role Portals Section
        item {
            Text(if (s.isRtl) "بوابات العمل والإدارة" else "Partner & Management Portals", style = MaterialTheme.typography.titleMedium)
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 5.dp,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column {
                    PortalMenuRow(
                        icon = Icons.Rounded.Storefront,
                        title = s.vendorPortal,
                        subtitle = if (s.isRtl) "إدارة متجرك، المنتجات، والطلبات الواردة" else "Manage your store, catalog & orders",
                        tint = MaterialTheme.colorScheme.primary,
                        tag = "open_vendor_portal",
                        onClick = onOpenVendor,
                    )
                    PortalMenuRow(
                        icon = Icons.Rounded.DeliveryDining,
                        title = s.driverPortal,
                        subtitle = if (s.isRtl) "استقبال طلبات التوصيل والأرباح" else "Accept deliveries & track earnings",
                        tint = WaselEmerald,
                        tag = "open_driver_portal",
                        onClick = onOpenDriver,
                    )
                    if (isAdmin) {
                        PortalMenuRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = s.adminPortal,
                            subtitle = if (s.isRtl) "الموافقات، المحاسبة، الهوية، والإعدادات" else "Approvals, accounting & brand settings",
                            tint = Color(0xFF7D4F2B),
                            tag = "open_admin_portal",
                            onClick = onOpenAdmin,
                        )
                    }
                }
            }
        }

        // Saved Addresses
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.addresses, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showAddAddress = true }) { Text(if (s.isRtl) "+ إضافة" else "+ Add") }
            }
        }
        if (savedAddresses.isEmpty()) {
            item {
                Text(
                    if (s.isRtl) "لم تقم بإضافة عناوين بعد" else "No saved addresses yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(savedAddresses) { addr ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectAddress(addr) },
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(addr.label, style = MaterialTheme.typography.titleSmall)
                            Text(addr.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Account Tools
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 5.dp,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column {
                    PortalMenuRow(
                        icon = Icons.Rounded.Notifications,
                        title = "${s.notifications}${if (unreadNotifs > 0) " ($unreadNotifs)" else ""}",
                        subtitle = if (s.isRtl) "تحديثات الطلبات والحساب" else "Order & account updates",
                        tint = MaterialTheme.colorScheme.primary,
                        tag = "open_notifications",
                        onClick = onOpenNotifications,
                    )
                    PortalMenuRow(
                        icon = Icons.Rounded.Favorite,
                        title = "${s.favorites} (${favoriteStores.size})",
                        subtitle = favoriteStores.joinToString(" · ") { it.nameAr }.ifBlank { if (s.isRtl) "لا توجد متاجر مفضلة بعد" else "No favorites yet" },
                        tint = MaterialTheme.colorScheme.primary,
                        tag = "favorites_row",
                        onClick = {},
                    )
                    PortalMenuRow(
                        icon = Icons.Rounded.SupportAgent,
                        title = s.support,
                        subtitle = if (s.isRtl) "ارفع شكوى أو تواصل مع الدعم" else "Submit a ticket or complaint",
                        tint = WaselEmerald,
                        tag = "open_support",
                        onClick = onOpenSupport,
                    )
                    PortalMenuRow(
                        icon = Icons.Rounded.Language,
                        title = "${if (s.isRtl) "اللغة:" else "Language:"} ${s.switchLang}",
                        subtitle = if (s.isRtl) "تبديل واجهة التطبيق فوراً (RTL / LTR)" else "Switch app layout direction",
                        tint = MaterialTheme.colorScheme.secondary,
                        tag = "switch_language_row",
                        onClick = onToggleLang,
                    )
                }
            }
        }

        if (onSignOut != null) {
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.signOut)
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile?.name.orEmpty()) }
        var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text(if (s.isRtl) "تعديل البيانات الشخصية" else "Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (s.isRtl) "الاسم" else "Name") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (s.isRtl) "رقم الهاتف" else "Phone") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, phone)
                    showEditProfile = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text(if (s.isRtl) "إلغاء" else "Cancel") } },
        )
    }

    if (showAddAddress) {
        var label by remember { mutableStateOf(if (s.isRtl) "المنزل" else "Home") }
        var details by remember { mutableStateOf("") }
        var lat by remember { mutableStateOf(0.0) }
        var lng by remember { mutableStateOf(0.0) }
        val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
                scope.launch {
                    LocationHelper.getCurrentLocation(context).onSuccess { (la, lo) ->
                        lat = la; lng = lo
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showAddAddress = false },
            title = { Text(if (s.isRtl) "إضافة عنوان جديد" else "Add New Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(if (s.isRtl) "اسم العنوان (المنزل/العمل)" else "Label") })
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(if (s.isRtl) "التفاصيل" else "Address Details") })
                    OutlinedButton(onClick = {
                        locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (lat != 0.0) "GPS ✓" else s.useCurrentLocation)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (details.isNotBlank()) {
                        onSaveAddress(SavedAddress(label, details, zones.firstOrNull()?.id.orEmpty(), lat, lng))
                        showAddAddress = false
                    }
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddAddress = false }) { Text(if (s.isRtl) "إلغاء" else "Cancel") } },
        )
    }
}

@Composable
private fun PortalMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text(s.notifications, style = MaterialTheme.typography.headlineMedium)
        }
        if (notifications.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Notifications,
                title = if (s.isRtl) "لا توجد إشعارات" else "No notifications",
                subtitle = "",
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notifications, key = { it.id }) { notif ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { if (!notif.read) onMarkRead(notif.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SupportScreen(
    tickets: List<SupportTicket>,
    onBack: () -> Unit,
    onCreateTicket: (orderId: String, subject: String, message: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var orderId by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text(s.support, style = MaterialTheme.typography.headlineMedium)
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (s.isRtl) "رفع شكوى أو طلب مساعدة" else "Open Support Ticket", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = orderId, onValueChange = { orderId = it }, label = { Text(if (s.isRtl) "رقم الطلب (اختياري)" else "Order ID (optional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(if (s.isRtl) "الموضوع" else "Subject") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text(if (s.isRtl) "تفاصيل المشكلة" else "Details") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                        Button(
                            onClick = {
                                if (subject.isNotBlank() && message.isNotBlank()) {
                                    onCreateTicket(orderId, subject, message)
                                    subject = ""; message = ""; orderId = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text(if (s.isRtl) "إرسال الشكوى" else "Submit Ticket") }
                    }
                }
            }
            items(tickets, key = { it.id }) { t ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.subject, style = MaterialTheme.typography.titleSmall)
                            StatusPill(t.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                        }
                        Text(t.message, style = MaterialTheme.typography.bodySmall)
                        if (t.adminReply.isNotBlank()) {
                            Text(
                                "${if (s.isRtl) "رد الإدارة:" else "Admin reply:"} ${t.adminReply}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WaselEmerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
