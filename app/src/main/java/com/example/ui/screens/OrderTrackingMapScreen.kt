package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.AccountingEngine
import com.example.data.DispatchEngine
import com.example.data.DriverProfile
import com.example.data.LocationHelper
import com.example.data.MarketplaceOrder
import com.example.data.OrderStatus
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private const val TILE_SIZE = 256.0
private const val MIN_ZOOM = 12
private const val MAX_ZOOM = 17

private val osmHttpClient = OkHttpClient.Builder().build()

private object OsmTileCache {
    private val map = LinkedHashMap<String, Bitmap>(64, 0.75f, true)

    @Synchronized
    fun get(key: String): Bitmap? = map[key]

    @Synchronized
    fun put(key: String, bmp: Bitmap) {
        map[key] = bmp
        if (map.size > 60) {
            val first = map.entries.iterator()
            if (first.hasNext()) {
                first.next()
                first.remove()
            }
        }
    }
}

private data class TileCoord(val z: Int, val x: Int, val y: Int) {
    val key: String get() = "$z/$x/$y"
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    val n = 2.0.pow(zoom)
    return (1.0 - asinh(tan(rad)) / PI) / 2.0 * n * TILE_SIZE
}

private fun lngToWorldX(lng: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    return (lng + 180.0) / 360.0 * n * TILE_SIZE
}

private fun worldXToLng(worldX: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    return worldX / (n * TILE_SIZE) * 360.0 - 180.0
}

private fun worldYToLat(worldY: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    val y = PI * (1.0 - 2.0 * worldY / (n * TILE_SIZE))
    return Math.toDegrees(kotlin.math.atan(kotlin.math.sinh(y)))
}

private suspend fun fetchOsmTile(tile: TileCoord): Bitmap? = withContext(Dispatchers.IO) {
    OsmTileCache.get(tile.key)?.let { return@withContext it }
    runCatching {
        val url = "https://tile.openstreetmap.org/${tile.z}/${tile.x}/${tile.y}.png"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "WaselMarketplaceAndroid/1.0 (https://wasel.app)")
            .build()
        osmHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val bytes = resp.body?.bytes() ?: return@withContext null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            OsmTileCache.put(tile.key, bmp)
            bmp
        }
    }.getOrNull()
}

@Composable
fun OrderTrackingMapScreen(
    order: MarketplaceOrder,
    driver: DriverProfile?,
    onBack: () -> Unit,
    onAdvanceLivePreview: ((orderId: String) -> Unit)? = null,
    onMarkDelivered: ((MarketplaceOrder) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val status = order.parsedStatus()

    val storeLat = if (order.storeLat != 0.0) order.storeLat else 29.9612
    val storeLng = if (order.storeLng != 0.0) order.storeLng else 31.2580
    val custLat = if (order.customerLat != 0.0) order.customerLat else 29.9560
    val custLng = if (order.customerLng != 0.0) order.customerLng else 31.2720

    val targetDriverLat = when {
        order.driverLat != 0.0 -> order.driverLat
        driver != null && driver.lastLat != 0.0 && status in listOf(OrderStatus.DRIVER_ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY) ->
            when (status) {
                OrderStatus.DRIVER_ASSIGNED -> storeLat * 0.8 + driver.lastLat * 0.2
                OrderStatus.PICKED_UP -> storeLat * 0.75 + custLat * 0.25
                OrderStatus.ON_THE_WAY -> storeLat * 0.32 + custLat * 0.68
                OrderStatus.DELIVERED -> custLat
                else -> storeLat
            }
        status == OrderStatus.PICKED_UP -> storeLat * 0.75 + custLat * 0.25
        status == OrderStatus.ON_THE_WAY -> storeLat * 0.32 + custLat * 0.68
        status == OrderStatus.DELIVERED -> custLat
        else -> storeLat
    }
    val targetDriverLng = when {
        order.driverLng != 0.0 -> order.driverLng
        driver != null && driver.lastLng != 0.0 && status in listOf(OrderStatus.DRIVER_ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY) ->
            when (status) {
                OrderStatus.DRIVER_ASSIGNED -> storeLng * 0.8 + driver.lastLng * 0.2
                OrderStatus.PICKED_UP -> storeLng * 0.75 + custLng * 0.25
                OrderStatus.ON_THE_WAY -> storeLng * 0.32 + custLng * 0.68
                OrderStatus.DELIVERED -> custLng
                else -> storeLng
            }
        status == OrderStatus.PICKED_UP -> storeLng * 0.75 + custLng * 0.25
        status == OrderStatus.ON_THE_WAY -> storeLng * 0.32 + custLng * 0.68
        status == OrderStatus.DELIVERED -> custLng
        else -> storeLng
    }

    val animDriverLat by animateFloatAsState(
        targetValue = targetDriverLat.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "driverLat",
    )
    val animDriverLng by animateFloatAsState(
        targetValue = targetDriverLng.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "driverLng",
    )

    val remainingKm = DispatchEngine.haversineKm(targetDriverLat, targetDriverLng, custLat, custLng)
    val etaMin = if (status == OrderStatus.DELIVERED) 0 else DispatchEngine.estimateEtaMinutes(remainingKm)

    var zoom by remember { mutableIntStateOf(15) }
    var centerLat by remember { mutableDoubleStateOf((storeLat + custLat) / 2.0) }
    var centerLng by remember { mutableDoubleStateOf((storeLng + custLng) / 2.0) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }

    // Fetch visible OSM tiles whenever center/zoom changes
    LaunchedEffect(zoom, centerLat, centerLng) {
        val maxIdx = (1 shl zoom) - 1
        val cx = floor(lngToWorldX(centerLng, zoom) / TILE_SIZE).toInt()
        val cy = floor(latToWorldY(centerLat, zoom) / TILE_SIZE).toInt()
        for (dx in -2..2) {
            for (dy in -2..2) {
                val tx = (cx + dx).coerceIn(0, maxIdx)
                val ty = (cy + dy).coerceIn(0, maxIdx)
                val tile = TileCoord(zoom, tx, ty)
                if (!loadedTiles.containsKey(tile.key)) {
                    fetchOsmTile(tile)?.let { bmp -> loadedTiles[tile.key] = bmp }
                }
            }
        }
    }

    // Pulse animation for live driver beacon
    val infinite = rememberInfiniteTransition(label = "beacon")
    val pulseRadius by infinite.animateFloat(
        initialValue = 16f,
        targetValue = 44f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart),
        label = "pulseRadius",
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart),
        label = "pulseAlpha",
    )

    // Periodically tick subtle live preview if caller allows
    LaunchedEffect(order.id, status) {
        while (false) {
            delay(5000)
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = WaselEmerald
    val surfaceColor = MaterialTheme.colorScheme.surface
    val driverDisplayName = order.driverName.ifBlank { driver?.name ?: if (s.isRtl) "مندوب واصل" else "Wasel Driver" }
    val driverDisplayPhone = order.driverPhone.ifBlank { driver?.phone.orEmpty() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top Bar
        Surface(color = surfaceColor, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tracking_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (s.isRtl) "تتبع الطلب #${order.id.take(8)}" else "Track #${order.id.take(8)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = order.storeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OrderStatusPill(status)
            }
        }

        // Interactive Pan/Zoom Map Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.05f)
                .background(Color(0xFFEDEBE6))
                .pointerInput(zoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val cw = lngToWorldX(centerLng, zoom) - pan.x.toDouble()
                        val ch = latToWorldY(centerLat, zoom) - pan.y.toDouble()
                        centerLng = worldXToLng(cw, zoom).coerceIn(-179.0, 179.0)
                        centerLat = worldYToLat(ch, zoom).coerceIn(-85.0, 85.0)
                        pinchAccum *= gestureZoom
                        if (pinchAccum > 1.35f && zoom < MAX_ZOOM) {
                            zoom += 1
                            pinchAccum = 1f
                        } else if (pinchAccum < 0.72f && zoom > MIN_ZOOM) {
                            zoom -= 1
                            pinchAccum = 1f
                        }
                    }
                }
                .testTag("live_tracking_map_canvas"),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerWX = lngToWorldX(centerLng, zoom)
                val centerWY = latToWorldY(centerLat, zoom)
                val originX = size.width / 2f - centerWX.toFloat()
                val originY = size.height / 2f - centerWY.toFloat()

                // Offline styled vector street-grid backdrop
                val gridStep = 64f
                var gx = ((originX % gridStep) + gridStep) % gridStep
                while (gx < size.width) {
                    drawLine(Color(0xFFDAD6CC), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 2f)
                    gx += gridStep
                }
                var gy = ((originY % gridStep) + gridStep) % gridStep
                while (gy < size.height) {
                    drawLine(Color(0xFFDAD6CC), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 2f)
                    gy += gridStep
                }

                // Draw loaded OSM tiles at exact Web Mercator positions
                val maxIdx = (1 shl zoom) - 1
                val startTx = floor((centerWX - size.width / 2.0) / TILE_SIZE).toInt()
                val endTx = floor((centerWX + size.width / 2.0) / TILE_SIZE).toInt()
                val startTy = floor((centerWY - size.height / 2.0) / TILE_SIZE).toInt()
                val endTy = floor((centerWY + size.height / 2.0) / TILE_SIZE).toInt()
                for (tx in startTx..endTx) {
                    for (ty in startTy..endTy) {
                        if (tx in 0..maxIdx && ty in 0..maxIdx) {
                            val bmp = loadedTiles["$zoom/$tx/$ty"]
                            if (bmp != null) {
                                val dx = (tx * TILE_SIZE + originX).roundToInt()
                                val dy = (ty * TILE_SIZE + originY).roundToInt()
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(dx, dy),
                                    dstSize = IntSize(TILE_SIZE.roundToInt() + 1, TILE_SIZE.roundToInt() + 1),
                                )
                            }
                        }
                    }
                }

                fun toScreen(lat: Double, lng: Double): Offset = Offset(
                    x = (lngToWorldX(lng, zoom) + originX).toFloat(),
                    y = (latToWorldY(lat, zoom) + originY).toFloat(),
                )

                val storePt = toScreen(storeLat, storeLng)
                val driverPt = toScreen(animDriverLat.toDouble(), animDriverLng.toDouble())
                val custPt = toScreen(custLat, custLng)

                // Control point for smooth curved route
                val midRemaining = Offset(
                    (driverPt.x + custPt.x) / 2f,
                    (driverPt.y + custPt.y) / 2f - 28f,
                )
                val remainingPath = Path().apply {
                    moveTo(driverPt.x, driverPt.y)
                    quadraticTo(midRemaining.x, midRemaining.y, custPt.x, custPt.y)
                }
                // Dashed remaining route (Driver -> Customer)
                drawPath(
                    path = remainingPath,
                    color = primary.copy(alpha = 0.85f),
                    style = Stroke(
                        width = 8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)),
                    ),
                )

                // Solid completed route (Store -> Driver)
                val completedPath = Path().apply {
                    moveTo(storePt.x, storePt.y)
                    quadraticTo(
                        (storePt.x + driverPt.x) / 2f,
                        (storePt.y + driverPt.y) / 2f - 20f,
                        driverPt.x,
                        driverPt.y,
                    )
                }
                drawPath(
                    path = completedPath,
                    color = secondary,
                    style = Stroke(width = 10f, cap = StrokeCap.Round),
                )

                // Store Pin
                drawCircle(Color.White, radius = 20f, center = storePt)
                drawCircle(primary, radius = 15f, center = storePt)
                drawCircle(Color.White, radius = 6f, center = storePt)

                // Customer Pin
                drawCircle(Color.White, radius = 20f, center = custPt)
                drawCircle(Color(0xFF1E1A18), radius = 15f, center = custPt)
                drawCircle(Color.White, radius = 6f, center = custPt)

                // Live Pulsing Driver Beacon
                if (!status.isTerminal()) {
                    drawCircle(secondary.copy(alpha = pulseAlpha), radius = pulseRadius, center = driverPt)
                }
                drawCircle(Color.White, radius = 24f, center = driverPt)
                drawCircle(secondary, radius = 19f, center = driverPt)
                drawCircle(Color.White, radius = 7f, center = driverPt)
            }

            // Legend Pill Top Start
            Surface(
                color = surfaceColor.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 3.dp,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LegendDotRow(primary, if (s.isRtl) "المتجر" else "Store")
                    LegendDotRow(secondary, if (s.isRtl) "موقع المندوب لحظياً" else "Driver (Live)")
                    LegendDotRow(Color(0xFF1E1A18), if (s.isRtl) "عنوان العميل" else "Customer")
                }
            }

            // ETA Floating Badge Top End
            Surface(
                color = if (status == OrderStatus.DELIVERED) WaselEmerald else Color(0xFF1E1A18),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (status == OrderStatus.DELIVERED) (if (s.isRtl) "وصل الطلب" else "Arrived") else "$etaMin ${s.minutes}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (status == OrderStatus.DELIVERED) "✓" else "$remainingKm km",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            // Map Controls (Zoom +, Zoom -, Fit Route, Center on Driver)
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MapControlButton(Icons.Rounded.Add, "Zoom In") { if (zoom < MAX_ZOOM) zoom += 1 }
                MapControlButton(Icons.Rounded.Remove, "Zoom Out") { if (zoom > MIN_ZOOM) zoom -= 1 }
                MapControlButton(Icons.Rounded.MyLocation, "Focus Driver") {
                    centerLat = targetDriverLat
                    centerLng = targetDriverLng
                    zoom = 16
                }
                MapControlButton(Icons.Rounded.FitScreen, "Fit Route") {
                    centerLat = (storeLat + custLat) / 2.0
                    centerLng = (storeLng + custLng) / 2.0
                    zoom = 14
                }
            }

            // OSM Attribution (required by OpenStreetMap usage policy)
            Surface(
                color = Color.White.copy(alpha = 0.82f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            ) {
                Text(
                    text = "© OpenStreetMap",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF374151),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Bottom Live Tracking Sheet
        Surface(
            color = surfaceColor,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth().weight(0.95f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Driver Contact Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(WaselEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = WaselEmerald, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = driverDisplayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (driverDisplayPhone.isNotBlank()) driverDisplayPhone else "GPS: ${String.format(java.util.Locale.US, "%.4f, %.4f", targetDriverLat, targetDriverLng)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (driverDisplayPhone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$driverDisplayPhone")))
                                    }
                                },
                                modifier = Modifier.background(WaselEmerald, CircleShape),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = {
                                LocationHelper.openExternalNavigation(
                                    context = context,
                                    lat = if (status == OrderStatus.DRIVER_ASSIGNED) storeLat else custLat,
                                    lng = if (status == OrderStatus.DRIVER_ASSIGNED) storeLng else custLng,
                                    label = order.deliveryAddress,
                                )
                            },
                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = s.openNavigation, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Live Preview Move Control (clearly labeled)
                if (!status.isTerminal() && onAdvanceLivePreview != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onAdvanceLivePreview(order.id) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("simulate_driver_step_button"),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (s.isRtl) "تحديث موقع المندوب (معاينة)" else "Update Driver Position")
                        }
                        if (onMarkDelivered != null) {
                            Button(
                                onClick = { onMarkDelivered(order) },
                                colors = ButtonDefaults.buttonColors(containerColor = WaselEmerald),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (s.isRtl) "تم التوصيل" else "Delivered")
                            }
                        }
                    }
                }

                // Order Route Details
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Text(order.storeName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    StatusPill(AccountingEngine.formatMoney(order.total, s.isRtl), MaterialTheme.colorScheme.primaryContainer, primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF1E1A18), modifier = Modifier.size(18.dp))
                    Text(order.deliveryAddress.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                HorizontalDivider()

                // Step-by-step live status timeline
                Text(if (s.isRtl) "مراحل توصيل الطلب" else "Delivery Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val steps = listOf(
                    OrderStatus.PENDING to (if (s.isRtl) "تم إرسال الطلب للمتجر" else "Order placed"),
                    OrderStatus.PREPARING to (if (s.isRtl) "المتجر يجهز طلبك" else "Store preparing order"),
                    OrderStatus.PICKED_UP to (if (s.isRtl) "استلم المندوب الطلب" else "Picked up by driver"),
                    OrderStatus.ON_THE_WAY to (if (s.isRtl) "المندوب في الطريق إليك" else "Driver on the way"),
                    OrderStatus.DELIVERED to (if (s.isRtl) "تم التوصيل بنجاح" else "Delivered"),
                )
                val currentOrderRank = when (status) {
                    OrderStatus.PENDING, OrderStatus.ACCEPTED -> 0
                    OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.WAITING_FOR_DRIVER, OrderStatus.DRIVER_ASSIGNED -> 1
                    OrderStatus.PICKED_UP -> 2
                    OrderStatus.ON_THE_WAY -> 3
                    OrderStatus.DELIVERED -> 4
                    else -> -1
                }
                steps.forEachIndexed { idx, (_, label) ->
                    val done = idx <= currentOrderRank
                    val current = idx == currentOrderRank
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (current) 16.dp else 12.dp)
                                .clip(CircleShape)
                                .background(if (done) WaselEmerald else MaterialTheme.colorScheme.outlineVariant),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                            color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDotRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        }
    }
}
