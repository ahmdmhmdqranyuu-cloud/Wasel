package com.aistudio.wasel.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.wasel.core.ui.theme.WaselBrandColors

data class WaselNavDestination(
    val label: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0,
)

enum class BackendConnectionState {
    CONFIGURED_ONLINE,
    CHECKING,
    OFFLINE,
    NOT_CONFIGURED,
}

@Composable
fun BackendStatusChip(
    state: BackendConnectionState,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, label) = when (state) {
        BackendConnectionState.CONFIGURED_ONLINE -> Triple(Color(0xFFE7F7ED), WaselBrandColors.Success, "متصل")
        BackendConnectionState.CHECKING -> Triple(Color(0xFFE6F1FE), Color(0xFF1D4ED8), "جاري الفحص")
        BackendConnectionState.OFFLINE -> Triple(Color(0xFFFEECEC), WaselBrandColors.Danger, "غير متصل")
        BackendConnectionState.NOT_CONFIGURED -> Triple(Color(0xFFFFF4E5), WaselBrandColors.Warning, "غير مهيأ")
    }
    Surface(
        modifier = modifier.testTag("backend_status_chip"),
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaselAdaptiveShell(
    destinations: List<WaselNavDestination>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    connectionState: BackendConnectionState,
    snackbarHostState: SnackbarHostState,
    refreshTestTag: String,
    onRefresh: () -> Unit,
    errorMessage: String?,
    onDismissError: () -> Unit,
    showChrome: Boolean = true,
    content: @Composable (Int) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && showChrome
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (showChrome) {
                    val active = destinations.getOrNull(selectedIndex)
                    TopAppBar(
                        title = {
                            Column {
                                Text(active?.title.orEmpty(), style = MaterialTheme.typography.titleLarge)
                            }
                        },
                        actions = {
                            BackendStatusChip(
                                state = connectionState,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag(refreshTestTag),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar {
                        destinations.forEachIndexed { idx, dest ->
                            NavigationBarItem(
                                selected = selectedIndex == idx,
                                onClick = { onSelectIndex(idx) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (dest.badgeCount > 0) {
                                                Badge {
                                                    Text(if (dest.badgeCount > 99) "99+" else "${dest.badgeCount}")
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEachIndexed { idx, dest ->
                            NavigationRailItem(
                                selected = selectedIndex == idx,
                                onClick = { onSelectIndex(idx) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (dest.badgeCount > 0) {
                                                Badge {
                                                    Text(if (dest.badgeCount > 99) "99+" else "${dest.badgeCount}")
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("${dest.testTag}_rail"),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (showChrome && !errorMessage.isNullOrBlank()) {
                        ErrorBanner(
                            message = errorMessage,
                            onDismiss = onDismissError,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    AnimatedContent(
                        targetState = selectedIndex,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "tabTransition",
                        modifier = Modifier.weight(1f),
                    ) { index ->
                        content(index)
                    }
                }
            }
        }
    }
}
