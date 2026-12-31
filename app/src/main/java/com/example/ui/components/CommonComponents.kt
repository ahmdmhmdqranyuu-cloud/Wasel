package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DispatchEngine
import com.example.data.LocationHelper
import com.example.data.OrderStatus
import com.example.data.WorkerImageUploader
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselCrimson
import com.example.ui.theme.WaselEmerald
import kotlinx.coroutines.launch

fun categoryIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "restaurant" -> Icons.Rounded.Restaurant
    "fastfood" -> Icons.Rounded.Fastfood
    "bakery" -> Icons.Rounded.BakeryDining
    "supermarket" -> Icons.Rounded.LocalGroceryStore
    "grocery" -> Icons.Rounded.ShoppingBasket
    "eco", "spice" -> Icons.Rounded.Eco
    "meat", "fish" -> Icons.Rounded.SetMeal
    "drink" -> Icons.Rounded.LocalCafe
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "beauty", "perfume" -> Icons.Rounded.Spa
    "clothing", "shoes" -> Icons.Rounded.Checkroom
    "watch" -> Icons.Rounded.Watch
    "phone" -> Icons.Rounded.Smartphone
    "electronics" -> Icons.Rounded.Devices
    "appliance" -> Icons.Rounded.Kitchen
    "cleaning" -> Icons.Rounded.CleaningServices
    else -> Icons.Rounded.Storefront
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun OrderStatusPill(status: OrderStatus) {
    val s = LocalAppStrings.current
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> WaselEmerald.copy(alpha = 0.14f) to WaselEmerald
        OrderStatus.CANCELLED, OrderStatus.FAILED -> WaselCrimson.copy(alpha = 0.14f) to WaselCrimson
        OrderStatus.ON_THE_WAY, OrderStatus.PICKED_UP, OrderStatus.DRIVER_ASSIGNED ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) to MaterialTheme.colorScheme.primary
        else -> WaselAmber.copy(alpha = 0.18f) to Color(0xFF92400E)
    }
    StatusPill(text = s.statusLabel(status), containerColor = bg, contentColor = fg)
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            action?.invoke()
        }
    }
}

@Composable
fun DrawableBannerImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun RemoteImageOrFallback(
    url: String,
    fallbackResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackResId) else null
    AsyncImage(
        model = url.ifBlank { fallbackResId },
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackResId),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun StarRatingRow(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (star in 1..5) {
            IconButton(onClick = { onRatingSelected(star) }) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "$star",
                    tint = if (star <= rating) WaselAmber else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun PhotoUploadButton(
    workerBaseUrl: String,
    label: String,
    onUploaded: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uploading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploading = true
            scope.launch {
                val res = WorkerImageUploader.uploadImage(context, workerBaseUrl, uri)
                uploading = false
                res.onSuccess(onUploaded).onFailure { onError(it.message ?: "فشل الرفع") }
            }
        }
    }

    OutlinedButton(
        onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        enabled = !uploading,
        modifier = Modifier.height(48.dp),
    ) {
        if (uploading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = label, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label)
    }
}

/**
 * Interactive route & ETA Canvas card (zero Maps SDK API key cost) with real Haversine distance
 * and one-tap external turn-by-turn navigation intent.
 */
@Composable
fun DeliveryRouteCard(
    storeName: String,
    storeLat: Double,
    storeLng: Double,
    customerAddress: String,
    customerLat: Double,
    customerLng: Double,
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val distanceKm = DispatchEngine.haversineKm(storeLat, storeLng, customerLat, customerLng)
    val etaMin = DispatchEngine.estimateEtaMinutes(distanceKm)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
                    val start = Offset(0f, size.height * 0.55f)
                    val end = Offset(size.width, size.height * 0.55f)
                    val progress = when (status) {
                        OrderStatus.DRIVER_ASSIGNED -> 0.15f
                        OrderStatus.PICKED_UP -> 0.35f
                        OrderStatus.ON_THE_WAY -> 0.68f
                        OrderStatus.DELIVERED -> 1f
                        else -> 0.05f
                    }
                    val driverX = start.x + (end.x - start.x) * progress
                    drawLine(
                        color = trackColor,
                        start = start,
                        end = end,
                        strokeWidth = 8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)),
                    )
                    drawLine(
                        color = secondary,
                        start = start,
                        end = Offset(driverX, start.y),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = primary, radius = 16f, center = start)
                    drawCircle(color = Color.White, radius = 7f, center = start)
                    drawCircle(color = secondary, radius = 18f, center = Offset(driverX, start.y))
                    drawCircle(color = Color.White, radius = 8f, center = Offset(driverX, start.y))
                    drawCircle(color = Color(0xFF1E1A18), radius = 16f, center = end)
                    drawCircle(color = Color.White, radius = 7f, center = end)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(storeName.take(18), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (distanceKm > 0) "${distanceKm} km · ~${etaMin} ${s.minutes}" else "~${etaMin} ${s.minutes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(customerAddress.take(18).ifBlank { "—" }, style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = {
                        LocationHelper.openExternalNavigation(
                            context = context,
                            lat = if (status == OrderStatus.DRIVER_ASSIGNED) storeLat else customerLat,
                            lng = if (status == OrderStatus.DRIVER_ASSIGNED) storeLng else customerLng,
                            label = if (status == OrderStatus.DRIVER_ASSIGNED) storeName else customerAddress,
                        )
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = s.openNavigation, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.openNavigation)
                }
            }
        }
    }
}
