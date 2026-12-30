package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryDrawable
import com.example.ui.components.categoryIcon
import com.example.ui.state.UiState
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.IceCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    productsState: UiState<List<Product>>,
    isAdmin: Boolean,
    onProductClick: (Product) -> Unit,
    onBuyClick: (Product) -> Unit,
    onOpenCustomOrder: (ProductCategory?) -> Unit,
    onOpenAdminAddProduct: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStatus by rememberSaveable { mutableStateOf("ALL") }

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()

    val filteredProducts by remember(allProducts, searchQuery, selectedCategory, selectedStatus, isAdmin) {
        derivedStateOf {
            allProducts.filter { p ->
                val visibleStatus = isAdmin || p.statusEnum != ProductStatus.DRAFT
                val matchesCategory = selectedCategory == null || p.category == selectedCategory
                val matchesStatus = when (selectedStatus) {
                    "AVAILABLE" -> p.statusEnum == ProductStatus.AVAILABLE
                    "SOLD" -> p.statusEnum == ProductStatus.SOLD
                    else -> true
                }
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    p.title.lowercase().contains(q) ||
                    p.description.lowercase().contains(q) ||
                    p.subcategory.lowercase().contains(q) ||
                    p.platformTech.lowercase().contains(q)
                visibleStatus && matchesCategory && matchesStatus && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_hub_foreground) else null
                        AsyncImage(
                            model = R.drawable.ic_hub_foreground,
                            contentDescription = "Zeeshan Digital Hub",
                            placeholder = iconPreview,
                            error = iconPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.dp, BorderGlow, RoundedCornerShape(11.dp)),
                        )
                        Column {
                            Text(
                                text = "Zeeshan Digital Hub",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Direct Android Apps, Websites & Games",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isAdmin) {
                        Surface(
                            onClick = onOpenAdminDashboard,
                            color = SapphirePrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("admin_shortcut_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Admin Dashboard",
                                    tint = IceCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IceCyan,
                                )
                            }
                        }
                    }
                }

                // Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.2f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, BorderGlow.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
                ) {
                    val heroPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_banner) else null
                    AsyncImage(
                        model = R.drawable.img_hero_banner,
                        contentDescription = "Digital Products Studio",
                        placeholder = heroPainter,
                        error = heroPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.92f),
                                        ObsidianBlack.copy(alpha = 0.58f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Real Code. Real Delivery.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Buy ready-made Android APKs, full-stack websites, and 2D games—or request custom builds across India.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 3,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = { onOpenCustomOrder(null) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_custom_order_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DesignServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Request Custom Build", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps, websites, games, tech…", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = IceCyan) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IceCyan,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceNavy,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = IceCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marketplace_search_input"),
                )

                // Categories Showcase
                SectionHeader(
                    title = "Categories",
                    subtitle = "Tap a category to filter products",
                    actionLabel = if (selectedCategory != null) "Show All" else null,
                    onAction = if (selectedCategory != null) ({ selectedCategory = null }) else null,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProductCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category.name
                        val previewImg = if (LocalInspectionMode.current) painterResource(categoryDrawable(category)) else null
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.92f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    selectedCategory = if (isSelected) null else category.name
                                }
                                .testTag("category_card_${category.name.lowercase()}"),
                            color = SurfaceNavy,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) IceCyan else BorderSubtle,
                            ),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = categoryDrawable(category),
                                    contentDescription = category.label,
                                    placeholder = previewImg,
                                    error = previewImg,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    ObsidianBlack.copy(alpha = 0.25f),
                                                    ObsidianBlack.copy(alpha = 0.90f),
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        tint = IceCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = category.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = category.startingLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceCyan,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Status Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("ALL" to "All Products", "AVAILABLE" to "Available", "SOLD" to "Sold").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedStatus == key,
                            onClick = { selectedStatus = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SapphirePrimary.copy(alpha = 0.28f),
                                selectedLabelColor = IceCyan,
                                containerColor = SurfaceNavy,
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedStatus == key,
                                borderColor = BorderSubtle,
                                selectedBorderColor = IceCyan,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                SectionHeader(
                    title = when (selectedCategory) {
                        ProductCategory.MOBILE_APP.name -> "Mobile Applications"
                        ProductCategory.WEBSITE.name -> "Websites & Systems"
                        ProductCategory.GAME.name -> "Android & 2D Games"
                        else -> "Digital Products"
                    },
                    subtitle = "${filteredProducts.size} live listing${if (filteredProducts.size == 1) "" else "s"}",
                    actionLabel = if (isAdmin) "Add New" else null,
                    onAction = if (isAdmin) onOpenAdminAddProduct else null,
                )
            }
        }

        when (productsState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = IceCyan)
                }
            }

            is UiState.Error -> item {
                EmptyStateCard(
                    icon = Icons.Rounded.Inventory2,
                    title = "Couldn't load products",
                    message = productsState.message,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }

            is UiState.Success -> {
                if (filteredProducts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Inventory2,
                            title = if (allProducts.isEmpty()) "No live products yet" else "No matching products",
                            message = if (allProducts.isEmpty()) {
                                if (isAdmin) {
                                    "Your catalog only shows real listings. Publish your first Android app, website, or game from the Admin Studio."
                                } else {
                                    "Zeeshan Digital Hub only displays real, verified products—no placeholder listings. Request a custom app, website, or game anytime!"
                                }
                            } else {
                                "Try clearing your search or category filter, or request a custom build tailored to your needs."
                            },
                            primaryLabel = if (isAdmin && allProducts.isEmpty()) "Add First Product" else "Request Custom Order",
                            onPrimaryClick = {
                                if (isAdmin && allProducts.isEmpty()) onOpenAdminAddProduct()
                                else onOpenCustomOrder(selectedCategory?.let { ProductCategory.fromRaw(it) })
                            },
                            secondaryLabel = if (isAdmin && allProducts.isEmpty()) "Open Admin Dashboard" else null,
                            onSecondaryClick = if (isAdmin && allProducts.isEmpty()) onOpenAdminDashboard else null,
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            onClick = { onProductClick(product) },
                            onBuyClick = { onBuyClick(product) },
                            onCustomOrderClick = { onOpenCustomOrder(product.categoryEnum) },
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                }
            }
        }
    }
}
