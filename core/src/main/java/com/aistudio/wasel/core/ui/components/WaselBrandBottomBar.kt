package com.aistudio.wasel.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.wasel.core.ui.theme.WaselBrandColors

data class BrandNavItem(
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector = icon,
    val badgeCount: Int = 0,
    val testTag: String,
)

@Composable
fun WaselBrandBottomBar(
    items: List<BrandNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    centerFabIcon: ImageVector? = null,
    centerFabDescription: String = "الفئات",
    onCenterFabClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = WaselBrandColors.Surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, WaselBrandColors.Border),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF8EC), Color(0xFFECDEC7)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                val splitIdx = if (centerFabIcon != null && items.size == 4) 2 else -1
                items.forEachIndexed { idx, item ->
                    if (idx == splitIdx) {
                        Spacer(modifier = Modifier.width(68.dp))
                    }
                    BrandNavTabButton(
                        item = item,
                        selected = selectedIndex == idx,
                        onClick = { onSelect(idx) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (centerFabIcon != null && onCenterFabClick != null) {
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .align(Alignment.BottomCenter)
                    .offset(y = (-24).dp)
                    .size(64.dp)
                    .shadow(10.dp, CircleShape, ambientColor = WaselBrandColors.BrandOrange, spotColor = WaselBrandColors.BrandOrange)
                    .clip(CircleShape)
                    .background(WaselBrandColors.SurfaceHighlight)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(WaselBrandColors.BrandOrangeBright, WaselBrandColors.BrandOrangeDeep),
                        ),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = Color.White),
                        onClick = onCenterFabClick,
                    )
                    .testTag("center_nav_fab"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = centerFabIcon,
                    contentDescription = centerFabDescription,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun BrandNavTabButton(
    item: BrandNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) WaselBrandColors.BrandOrange else Color(0xFF4B5563)
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                onClick = onClick,
            )
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = if (selected) item.activeIcon else item.icon,
                contentDescription = item.label,
                tint = tint,
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .size(24.dp),
            )
            if (item.badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(WaselBrandColors.BrandOrange)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp,
                    )
                }
            }
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
