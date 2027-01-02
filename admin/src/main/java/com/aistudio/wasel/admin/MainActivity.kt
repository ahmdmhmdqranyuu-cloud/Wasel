package com.aistudio.wasel.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.wasel.core.ui.components.WaselAdaptiveShell
import com.aistudio.wasel.core.ui.components.WaselNavDestination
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

    val destinations = listOf(
        WaselNavDestination("ملخص", "لوحة الإدارة", Icons.Rounded.Dashboard, "admin_tab_overview", badgeCount = state.overview.activeOrders),
        WaselNavDestination("المتاجر", "المتاجر والعمولات", Icons.Rounded.Storefront, "admin_tab_merchants", badgeCount = state.overview.pendingStores),
        WaselNavDestination("الأعضاء", "المندوبون والمستخدمون", Icons.Rounded.Group, "admin_tab_members", badgeCount = state.overview.pendingDrivers),
        WaselNavDestination("الإعدادات", "الإعدادات العامة", Icons.Rounded.Settings, "admin_tab_settings"),
    )

    WaselAdaptiveShell(
        destinations = destinations,
        selectedIndex = tab,
        onSelectIndex = { tab = it },
        connectionState = state.connectionState,
        snackbarHostState = snackbarHostState,
        refreshTestTag = "admin_refresh_button",
        onRefresh = vm::refreshAll,
        errorMessage = state.errorMessage,
        onDismissError = vm::clearMessages,
    ) { currentTab ->
        when (currentTab) {
            0 -> AdminOverviewTab(
                state = state,
                onSettleLedger = vm::settleLedger,
                onUpdatePayout = { id, st -> vm.updatePayoutStatus(id, st) },
            )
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
