package com.aistudio.wasel.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.wasel.core.ui.components.ErrorBanner
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.ui.theme.WaselCoreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaselCoreTheme(
                primaryColor = WaselBrandColors.AdminPrimary,
                primaryContainerColor = WaselBrandColors.AdminContainer,
            ) {
                AdminAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminAppRoot(vm: AdminViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessages()
        }
    }

    if (!state.sessionReady) return

    if (state.user == null) {
        AdminLoginScreen(
            isConfigured = state.isConfigured,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = vm::clearMessages,
            onLogin = vm::login,
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (tab) {
                            0 -> "لوحة الإدارة"
                            1 -> "المتاجر والعمولات"
                            2 -> "المندوبون والمستخدمون"
                            else -> "الإعدادات العامة"
                        },
                    )
                },
                actions = {
                    IconButton(
                        onClick = vm::refreshAll,
                        modifier = Modifier.testTag("admin_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "ملخص") },
                    label = { Text("ملخص") },
                    modifier = Modifier.testTag("admin_tab_overview"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Storefront, contentDescription = "المتاجر") },
                    label = { Text("المتاجر") },
                    modifier = Modifier.testTag("admin_tab_merchants"),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.Group, contentDescription = "الأعضاء") },
                    label = { Text("الأعضاء") },
                    modifier = Modifier.testTag("admin_tab_members"),
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات") },
                    label = { Text("الإعدادات") },
                    modifier = Modifier.testTag("admin_tab_settings"),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            state.errorMessage?.let { msg ->
                ErrorBanner(
                    message = msg,
                    onDismiss = vm::clearMessages,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> AdminOverviewTab(state = state, onSettleLedger = vm::settleLedger)
                    1 -> AdminMerchantsTab(
                        stores = state.stores,
                        defaultCommission = state.settings.defaultCommissionPercent,
                        onUpdateStatus = vm::updateStoreStatus,
                        onToggleFeatured = vm::toggleStoreFeatured,
                        onUpdateCommission = vm::updateStoreCommission,
                    )
                    2 -> AdminDriversAndUsersTab(
                        drivers = state.drivers,
                        users = state.users,
                        currentAdminId = state.user?.id.orEmpty(),
                        onUpdateDriverStatus = vm::updateDriverStatus,
                        onToggleUserSuspended = vm::toggleUserSuspended,
                    )
                    else -> AdminSettingsTab(
                        state = state,
                        onSaveSettings = vm::saveSettings,
                        onUpsertCoupon = vm::upsertCoupon,
                        onDeleteCoupon = vm::deleteCoupon,
                        onUpsertZone = vm::upsertZone,
                        onLogout = vm::logout,
                    )
                }
            }
        }
    }
}
