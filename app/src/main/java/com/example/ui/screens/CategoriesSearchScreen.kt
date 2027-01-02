package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import com.aistudio.wasel.core.ui.components.GlossyOrangeCategoryCard
import com.aistudio.wasel.core.ui.components.WASEL_COMMERCIAL_CATEGORIES
import com.aistudio.wasel.core.ui.components.WaselSectionTitle
import com.aistudio.wasel.core.ui.components.WaselWarmSurfaceBrush
import com.aistudio.wasel.core.ui.components.waselCategoryDrawableRes
import com.aistudio.wasel.core.ui.components.waselCategoryIconFor
import com.aistudio.wasel.core.ui.theme.WaselBrandColors
import com.example.R
import com.example.data.AccountingEngine
import com.example.data.Category
import com.example.data.Product
import com.example.data.Store
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RemoteImageOrFallback
import com.example.ui.strings.LocalAppStrings

@Composable
fun CategoriesScreen(
    categories: List<Category>,
    onSelectCategory: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val s = LocalAppStrings.current

    // Combine server categories with the full 33 commercial catalog categories
    val itemsList = remember(categories) {
        val active = categories.filter { it.active }
        if (active.size >= WASEL_COMMERCIAL_CATEGORIES.size) {
            active
        } else {
            val existingIds = active.map { it.id }.toSet()
            val merged = active.toMutableList()
            WASEL_COMMERCIAL_CATEGORIES.forEachIndexed { idx, seed ->
                if (seed.slug !in existingIds) {
                    merged.add(
                        Category(
                            id = seed.slug,
                            nameAr = seed.nameAr,
                            nameEn = seed.nameEn,
                            iconKey = seed.iconKey,
                            sortOrder = (active.size + idx).toLong(),
                        ),
                    )
                }
            }
            merged
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WaselWarmSurfaceBrush),
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                WaselSectionTitle(
                    title = if (s.isRtl) "الأقسام التجارية" else "Commercial Categories",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
            items(itemsList, key = { it.id }) { cat ->
                val label = if (s.isRtl) cat.nameAr else cat.nameEn.ifBlank { cat.nameAr }
                val key = "${cat.iconKey} ${cat.nameAr} ${cat.id}"
                GlossyOrangeCategoryCard(
                    label = label,
                    icon = waselCategoryIconFor(key),
                    imageRes = waselCategoryDrawableRes(key),
                    compact = false,
                    selected = false,
                    onClick = { onSelectCategory(cat.id) },
                    modifier = Modifier.testTag("category_tile_${cat.id}"),
                )
            }
        }
    }
}

@Composable
fun SearchScreen(
    initialCategoryFilter: String?,
    stores: List<Store>,
    products: List<Product>,
    favoriteStoreIds: List<String>,
    onClearCategoryFilter: () -> Unit,
    onSelectStore: (Store) -> Unit,
    onSelectProduct: (Product, Store) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("wasel_customer_prefs", Context.MODE_PRIVATE)
    }
    var recentSearches by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("recent_searches", "[]") ?: "[]")
                List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }.take(6)
            }.getOrDefault(emptyList()),
        )
    }

    fun persistRecent(raw: String) {
        val term = raw.trim()
        if (term.length < 2) return
        val updated = (listOf(term) + recentSearches.filterNot { it.equals(term, ignoreCase = true) }).take(6)
        recentSearches = updated
        prefs.edit().putString("recent_searches", JSONArray(updated).toString()).apply()
    }

    fun clearRecent() {
        recentSearches = emptyList()
        prefs.edit().remove("recent_searches").apply()
    }

    var query by remember { mutableStateOf("") }
    var searchTab by remember { mutableStateOf(0) } // 0 = Stores, 1 = Products

    val popularSuggestions = remember(stores, products, s.isRtl) {
        val fromStores = stores.sortedByDescending { it.ratingAvg }.take(3).map {
            if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr }
        }
        val fromProducts = products.sortedByDescending { it.bestseller }.take(3).map {
            if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr }
        }
        val fromCategories = WASEL_COMMERCIAL_CATEGORIES.take(4).map {
            if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr }
        }
        (fromStores + fromProducts + fromCategories)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(8)
    }

    val liveSuggestions = remember(query, stores, products, popularSuggestions, s.isRtl) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else {
            val candidates = buildList {
                stores.forEach {
                    add(if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr })
                }
                products.forEach {
                    add(if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr })
                }
                WASEL_COMMERCIAL_CATEGORIES.forEach {
                    add(if (s.isRtl) it.nameAr else it.nameEn.ifBlank { it.nameAr })
                }
            }
            candidates
                .map { it.trim() }
                .filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .take(6)
        }
    }

    val filteredStores = remember(stores, query, initialCategoryFilter) {
        stores.filter { store ->
            val catMatch = initialCategoryFilter.isNullOrBlank() || store.categoryId == initialCategoryFilter
            val qMatch = query.isBlank() ||
                store.nameAr.contains(query, ignoreCase = true) ||
                store.nameEn.contains(query, ignoreCase = true) ||
                store.descriptionAr.contains(query, ignoreCase = true)
            catMatch && qMatch
        }
    }

    val filteredProducts = remember(products, query, initialCategoryFilter) {
        products.filter { prod ->
            val catMatch = initialCategoryFilter.isNullOrBlank() || prod.categoryId == initialCategoryFilter
            val qMatch = query.isBlank() ||
                prod.nameAr.contains(query, ignoreCase = true) ||
                prod.nameEn.contains(query, ignoreCase = true) ||
                prod.descriptionAr.contains(query, ignoreCase = true)
            catMatch && qMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.searchHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = WaselBrandColors.BrandOrange) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = if (s.isRtl) "مسح البحث" else "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { persistRecent(query) }),
            shape = RoundedCornerShape(999.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = WaselBrandColors.BrandOrange,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input"),
        )

        if (query.isBlank() && recentSearches.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (s.isRtl) "عمليات البحث الأخيرة" else "Recent searches",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(
                        onClick = { clearRecent() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_recent_searches_button"),
                    ) {
                        Text(
                            text = if (s.isRtl) "مسح" else "Clear",
                            color = WaselBrandColors.BrandOrange,
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentSearches, key = { "recent_$it" }) { term ->
                        AssistChip(
                            onClick = {
                                query = term
                                persistRecent(term)
                            },
                            label = { Text(term, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("recent_search_chip"),
                        )
                    }
                }
            }
        }

        val activeSuggestions = if (query.isBlank()) popularSuggestions else liveSuggestions
        if (activeSuggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (query.isBlank()) {
                        if (s.isRtl) "اقتراحات شائعة" else "Popular suggestions"
                    } else {
                        if (s.isRtl) "اقتراحات مطابقة" else "Matching suggestions"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeSuggestions, key = { "suggest_$it" }) { suggestion ->
                        AssistChip(
                            onClick = {
                                query = suggestion
                                persistRecent(suggestion)
                            },
                            label = { Text(suggestion, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = WaselBrandColors.BrandOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("search_suggestion_chip"),
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = searchTab == 0,
                onClick = { searchTab = 0 },
                label = { Text(if (s.isRtl) "المتاجر (${filteredStores.size})" else "Stores (${filteredStores.size})") },
            )
            FilterChip(
                selected = searchTab == 1,
                onClick = { searchTab = 1 },
                label = { Text(if (s.isRtl) "المنتجات (${filteredProducts.size})" else "Products (${filteredProducts.size})") },
            )
            if (!initialCategoryFilter.isNullOrBlank()) {
                val filterLabel = remember(initialCategoryFilter) {
                    WASEL_COMMERCIAL_CATEGORIES.firstOrNull { it.slug == initialCategoryFilter }?.nameAr ?: initialCategoryFilter
                }
                FilterChip(
                    selected = true,
                    onClick = onClearCategoryFilter,
                    label = { Text(filterLabel) },
                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = if (s.isRtl) "إزالة الفلتر" else "Remove filter", modifier = Modifier.size(16.dp)) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (searchTab == 0) {
                if (filteredStores.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.SearchOff,
                            title = if (s.isRtl) "لا توجد متاجر مطابقة" else "No matching stores",
                            subtitle = if (s.isRtl) "جرّب كلمات بحث مختلفة أو امسح الفلتر." else "Try another keyword or clear the filter.",
                        )
                    }
                } else {
                    items(filteredStores, key = { it.id }) { store ->
                        StoreCard(
                            store = store,
                            isFavorite = store.id in favoriteStoreIds,
                            onToggleFavorite = { onToggleFavoriteStore(store.id) },
                            onClick = {
                                if (query.isNotBlank()) persistRecent(query)
                                onSelectStore(store)
                            },
                        )
                    }
                }
            } else {
                if (filteredProducts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.SearchOff,
                            title = if (s.isRtl) "لا توجد منتجات مطابقة" else "No matching products",
                            subtitle = if (s.isRtl) "جرّب البحث باسم منتج آخر." else "Try searching for another product name.",
                        )
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        val store = stores.firstOrNull { it.id == product.storeId }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (query.isNotBlank()) persistRecent(query)
                                    if (store != null) onSelectProduct(product, store)
                                },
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
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (s.isRtl) product.nameAr else product.nameEn.ifBlank { product.nameAr },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                    )
                                    Text(
                                        store?.nameAr.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WaselBrandColors.Muted,
                                    )
                                    Text(
                                        AccountingEngine.formatMoney(product.price, s.isRtl),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WaselBrandColors.BrandOrange,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
