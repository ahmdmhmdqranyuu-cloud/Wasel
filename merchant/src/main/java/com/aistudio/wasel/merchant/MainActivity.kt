package com.aistudio.wasel.merchant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Refresh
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
import com.aistudio.wasel.core.ui.components.RoleAuthScreen
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.aistudio.wasel.core.ui.theme.WaselCoreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaselCoreTheme(
                primaryColor = WaselBrandColors.MerchantPrimary,
                primaryContainerColor = WaselBrandColors.MerchantContainer,
            ) {
                MerchantAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MerchantAppRoot(vm: MerchantViewModel = viewModel()) {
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
        RoleAuthScreen(
            appTitle = "واصل شريك — التجار",
            appSubtitle = "أدر متجرك ومنتجاتك واستقبل الطلبات وتابع صافي أرباحك",
            role = "MERCHANT",
            icon = Icons.Rounded.Storefront,
            isConfigured = state.isConfigured,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onClearError = vm::clearMessages,
            onLogin = vm::login,
            onRegister = { name, email, phone, password, _, _, _ ->
                vm.register(name, email, phone, password)
            },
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
                            0 -> "الطلبات الواردة"
                            1 -> "متجري ومنتجاتي"
                            else -> "التقارير والأرباح"
                        },
                    )
                },
                actions = {
                    IconButton(
                        onClick = vm::refreshAll,
                        modifier = Modifier.testTag("merchant_refresh_button"),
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
                    icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "الطلبات") },
                    label = { Text("الطلبات") },
                    modifier = Modifier.testTag("merchant_tab_orders"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.Storefront, contentDescription = "المتجر") },
                    label = { Text("المتجر") },
                    modifier = Modifier.testTag("merchant_tab_store"),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.Assessment, contentDescription = "التقارير") },
                    label = { Text("التقارير") },
                    modifier = Modifier.testTag("merchant_tab_reports"),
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
                    0 -> MerchantOrdersTab(
                        orders = state.orders,
                        onAccept = vm::acceptOrder,
                        onReject = vm::rejectOrder,
                        onPrepare = vm::prepareOrder,
                        onReady = vm::markOrderReady,
                    )
                    1 -> MerchantStoreAndProductsTab(state = state, vm = vm)
                    else -> MerchantReportsTab(state = state, onLogout = vm::logout)
                }
            }
        }
    }
}
