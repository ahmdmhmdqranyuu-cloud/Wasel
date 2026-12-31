package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountingEngine
import com.example.data.Product
import com.example.data.Store
import com.example.ui.components.RemoteImageOrFallback
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.WaselAmber
import com.example.ui.theme.WaselEmerald

@Composable
fun StoreDetailScreen(
    store: Store,
    products: List<Product>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectProduct: (Product) -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var searchInStore by remember { mutableStateOf("") }
    val storeProducts = remember(products, store.id, searchInStore) {
        products.filter { it.storeId == store.id && (searchInStore.isBlank() || it.nameAr.contains(searchInStore, ignoreCase = true) || it.nameEn.contains(searchInStore, ignoreCase = true)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                RemoteImageOrFallback(
                    url = store.coverUrl,
                    fallbackResId = R.drawable.img_hero_food,
                    contentDescription = store.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.9f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.Black)
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.9f), CircleShape),
                    ) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = s.favorites,
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.Black,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .size(64.dp),
                ) {
                    RemoteImageOrFallback(
                        url = store.logoUrl,
                        fallbackResId = R.drawable.ic_wasel_logo,
                        contentDescription = store.nameAr,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (s.isRtl) store.nameAr else store.nameEn.ifBlank { store.nameAr },
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        text = if (store.openNow) s.openNow else s.closed,
                        containerColor = if (store.openNow) WaselEmerald else Color(0xFF4B5563),
                        contentColor = Color.White,
                    )
                }
                if (store.descriptionAr.isNotBlank()) {
                    Text(store.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = WaselAmber, modifier = Modifier.size(18.dp))
                        Text(
                            if (store.ratingCount > 0) "${String.format(java.util.Locale.US, "%.1f", store.ratingAvg)} (${store.ratingCount})" else (if (s.isRtl) "جديد" else "New"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${store.estimatedMinutes} ${s.minutes}", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(AccountingEngine.formatMoney(store.deliveryFee, s.isRtl), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = searchInStore,
                    onValueChange = { searchInStore = it },
                    placeholder = { Text(if (s.isRtl) "ابحث داخل المتجر..." else "Search inside store...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        items(storeProducts, key = { it.id }) { product ->
            val discount = product.discountPercent()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectProduct(product) }
                    .testTag("product_row_${product.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RemoteImageOrFallback(
                        url = product.imageUrls.firstOrNull().orEmpty(),
                        fallbackResId = R.drawable.img_hero_market,
                        contentDescription = product.nameAr,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (product.descriptionAr.isNotBlank()) {
                            Text(
                                product.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                AccountingEngine.formatMoney(product.price, s.isRtl),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            if (discount > 0) {
                                Text(
                                    AccountingEngine.formatMoney(product.originalPrice, s.isRtl),
                                    style = MaterialTheme.typography.labelSmall,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                StatusPill(
                                    text = "-$discount%",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = s.addToCart, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    store: Store,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: (qty: Int, option: String, addons: List<String>, note: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var qty by remember { mutableIntStateOf(1) }
    var selectedOption by remember { mutableStateOf(product.options.firstOrNull().orEmpty()) }
    var selectedAddons by remember { mutableStateOf<List<String>>(emptyList()) }
    var note by remember { mutableStateOf("") }
    val gallery = product.imageUrls.ifEmpty { listOf("") }
    val pager = rememberPagerState(pageCount = { gallery.size })

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { idx ->
                    RemoteImageOrFallback(
                        url = gallery[idx],
                        fallbackResId = R.drawable.img_hero_food,
                        contentDescription = product.nameAr,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.9f), CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.Black)
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.9f), CircleShape),
                    ) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = s.favorites,
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.Black,
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(store.nameAr, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        AccountingEngine.formatMoney(product.price, s.isRtl),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (product.discountPercent() > 0) {
                        Text(
                            AccountingEngine.formatMoney(product.originalPrice, s.isRtl),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                        StatusPill(
                            text = "-${product.discountPercent()}%",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (product.descriptionAr.isNotBlank()) {
                    Text(product.descriptionAr, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (product.options.isNotEmpty()) {
                    Text(if (s.isRtl) "الخيارات" else "Options", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        product.options.forEach { opt ->
                            FilterChip(
                                selected = selectedOption == opt,
                                onClick = { selectedOption = opt },
                                label = { Text(opt) },
                            )
                        }
                    }
                }

                if (product.addons.isNotEmpty()) {
                    Text(if (s.isRtl) "الإضافات" else "Add-ons", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        product.addons.forEach { addon ->
                            val picked = addon in selectedAddons
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedAddons = if (picked) selectedAddons - addon else selectedAddons + addon
                                },
                                label = { Text(addon) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(s.orderNotes) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Sticky Add-to-Cart Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (qty > 1) qty-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                        }
                        Text("$qty", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 6.dp))
                        IconButton(onClick = { qty++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                        }
                    }
                }
                Button(
                    onClick = {
                        onAddToCart(qty, selectedOption, selectedAddons, note)
                        onBack()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("add_to_cart_button"),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${s.addToCart} · ${AccountingEngine.formatMoney(product.price * qty, s.isRtl)}")
                }
            }
        }
    }
}
