package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomRequest
import com.example.data.CustomRequestStatus
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.data.PricingType
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductDeliverable
import com.example.data.ProductStatus
import com.example.data.StoreSettings
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.AdminMetricTile
import com.example.ui.components.BadgeTone
import com.example.ui.components.DarkTextField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDateShort
import com.example.ui.state.AdminDashboardStats
import com.example.ui.state.UiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IndigoInfo
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminScreen(
    stats: AdminDashboardStats,
    productsState: UiState<List<Product>>,
    deliverablesState: UiState<List<ProductDeliverable>>,
    ordersState: UiState<List<Order>>,
    requestsState: UiState<List<CustomRequest>>,
    ticketsState: UiState<List<SupportTicket>>,
    usersState: UiState<List<UserProfile>>,
    storeSettings: StoreSettings,
    isBusy: Boolean,
    openNewProductInitially: Boolean = false,
    onBack: () -> Unit,
    onSaveProduct: (
        existingId: String?,
        title: String,
        category: ProductCategory,
        subcategory: String,
        description: String,
        features: List<String>,
        priceInr: Long,
        pricingType: PricingType,
        status: ProductStatus,
        imageUrl: String,
        screenshotUrls: List<String>,
        demoVideoUrl: String,
        liveDemoUrl: String,
        version: String,
        platformTech: String,
        vaultDownloadUrl: String,
        vaultFileName: String,
        vaultFileSize: String,
        vaultInstructions: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteProduct: (String, () -> Unit) -> Unit,
    onUpdateOrder: (String, PaymentStatus, OrderStatus, Long, String, String, String, () -> Unit) -> Unit,
    onUpdateCustomRequest: (String, CustomRequestStatus, Long, String, () -> Unit) -> Unit,
    onReplyTicket: (String, TicketStatus, String, () -> Unit) -> Unit,
    onSaveStoreSettings: (StoreSettings, () -> Unit) -> Unit,
) {
    BackHandler(onBack = onBack)
    var activeTab by remember { mutableStateOf(if (openNewProductInitially) 1 else 0) }
    var showProductEditor by remember(openNewProductInitially) { mutableStateOf(openNewProductInitially) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var editingQuote by remember { mutableStateOf<CustomRequest?>(null) }
    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val deliverables = (deliverablesState as? UiState.Success)?.data.orEmpty()
    val deliverablesByProduct = remember(deliverables) { deliverables.associateBy { it.productId.ifBlank { it.id } } }
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Admin Studio", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Real-time store & payment control", style = MaterialTheme.typography.labelSmall, color = IceCyan)
                }
            }
            IconButton(onClick = { showSettingsDialog = true }, modifier = Modifier.testTag("admin_settings_button")) {
                Icon(Icons.Rounded.Settings, contentDescription = "Store & UPI Settings", tint = IceCyan)
            }
        }

        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "Reports",
                "Products (${products.size})",
                "Orders (${orders.size})",
                "Quotes (${requests.size})",
                "Support (${tickets.size})",
                "Customers (${users.size})",
            ).forEachIndexed { idx, label ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SapphirePrimary.copy(alpha = 0.28f),
                        selectedLabelColor = IceCyan,
                        containerColor = SurfaceNavy,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (activeTab) {
                // --- OVERVIEW & REVENUE REPORTS ---
                0 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminMetricTile("Verified Revenue", formatInr(stats.verifiedRevenueInr), Icons.Rounded.CurrencyRupee, EmeraldSuccess, Modifier.weight(1f))
                                AdminMetricTile("Pending Checks", stats.pendingVerificationCount.toString(), Icons.Rounded.PendingActions, AmberWarning, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminMetricTile("Total Orders", stats.totalOrders.toString(), Icons.Rounded.ShoppingBag, IceCyan, Modifier.weight(1f))
                                AdminMetricTile("Delivered", stats.deliveredCount.toString(), Icons.Rounded.Verified, EmeraldSuccess, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminMetricTile("Open Quotes", stats.openCustomRequestsCount.toString(), Icons.Rounded.Inventory2, IndigoInfo, Modifier.weight(1f))
                                AdminMetricTile("Open Tickets", stats.openTicketsCount.toString(), Icons.Rounded.SupportAgent, AmberWarning, Modifier.weight(1f))
                            }

                            // Revenue Breakdown Canvas Bar Chart
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text("Verified Revenue by Category", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    val maxVal = (stats.revenueByCategory.values.maxOrNull() ?: 0L).coerceAtLeast(1L)
                                    ProductCategory.entries.forEach { cat ->
                                        val amount = stats.revenueByCategory[cat] ?: 0L
                                        val fraction = (amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                        val barColor = when (cat) {
                                            ProductCategory.MOBILE_APP -> SapphirePrimary
                                            ProductCategory.WEBSITE -> IceCyan
                                            ProductCategory.GAME -> IndigoInfo
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(cat.label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                                Text(formatInr(amount), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                            }
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(10.dp),
                                            ) {
                                                drawRoundRect(
                                                    color = SurfaceHighlight,
                                                    cornerRadius = CornerRadius(8f, 8f),
                                                )
                                                if (fraction > 0f) {
                                                    drawRoundRect(
                                                        color = barColor,
                                                        size = Size(size.width * fraction, size.height),
                                                        cornerRadius = CornerRadius(8f, 8f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Store UPI Config Quick Banner
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, if (storeSettings.upiId.isBlank()) AmberWarning.copy(alpha = 0.5f) else BorderGlow),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (storeSettings.upiId.isBlank()) "Configure UPI Payment ID" else "Active UPI: ${storeSettings.upiId}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (storeSettings.upiId.isBlank()) AmberWarning else EmeraldSuccess,
                                        )
                                        Text(
                                            text = "Customers pay directly to this UPI ID and submit their UTR.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    TextButton(onClick = { showSettingsDialog = true }) {
                                        Text("Edit", color = IceCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- PRODUCTS & VAULT ---
                1 -> {
                    item {
                        Button(
                            onClick = { editingProduct = null; showProductEditor = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .height(50.dp)
                                .testTag("admin_add_product_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Product & Vault File", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (products.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Inventory2,
                                title = "No products added yet",
                                message = "Tap above to list your first Android app, website, or game with real pricing and protected delivery links.",
                                modifier = Modifier.widthIn(max = 760.dp),
                            )
                        }
                    } else {
                        items(products, key = { it.id }) { prod ->
                            val hasVault = deliverablesByProduct[prod.id]?.downloadUrl?.isNotBlank() == true
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(prod.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("${prod.categoryEnum.shortLabel} • ${prod.formattedPrice()}", style = MaterialTheme.typography.bodySmall, color = IceCyan)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(
                                                label = prod.statusEnum.label,
                                                tone = when (prod.statusEnum) {
                                                    ProductStatus.AVAILABLE -> BadgeTone.SUCCESS
                                                    ProductStatus.SOLD -> BadgeTone.ERROR
                                                    ProductStatus.DRAFT -> BadgeTone.WARNING
                                                },
                                            )
                                            StatusBadge(
                                                label = if (hasVault) "Vault Ready" else "No File Link",
                                                tone = if (hasVault) BadgeTone.INFO else BadgeTone.NEUTRAL,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { editingProduct = prod; showProductEditor = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = IceCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- ORDERS & PAYMENTS ---
                2 -> {
                    if (orders.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.ShoppingBag, "No orders yet", "Real customer orders and UTR payment submissions will appear here.", modifier = Modifier.widthIn(max = 760.dp))
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, if (order.orderStatusEnum == OrderStatus.UNDER_REVIEW) AmberWarning.copy(alpha = 0.6f) else BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(order.receiptNumber, style = MaterialTheme.typography.labelSmall, color = IceCyan)
                                        StatusBadge(
                                            label = order.orderStatusEnum.label,
                                            tone = when (order.orderStatusEnum) {
                                                OrderStatus.DELIVERED, OrderStatus.CONFIRMED -> BadgeTone.SUCCESS
                                                OrderStatus.UNDER_REVIEW, OrderStatus.AWAITING_PAYMENT -> BadgeTone.WARNING
                                                else -> BadgeTone.ERROR
                                            },
                                        )
                                    }
                                    Text(order.productTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${order.customerName} (${order.customerEmail})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Amount: ${formatInr(order.amountInr)} • Payment: ${order.paymentStatusEnum.label}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    if (order.transactionRef.isNotBlank()) {
                                        Text("UTR / Ref: ${order.transactionRef}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                    }
                                    Button(
                                        onClick = { editingOrder = order },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("Verify Payment / Deliver Product", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- CUSTOM QUOTES ---
                3 -> {
                    if (requests.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.Inventory2, "No custom requests", "Customer project briefs waiting for quotations will appear here.", modifier = Modifier.widthIn(max = 760.dp))
                        }
                    } else {
                        items(requests, key = { it.id }) { req ->
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(req.categoryEnum.label, style = MaterialTheme.typography.labelMedium, color = IceCyan)
                                        StatusBadge(label = req.statusEnum.label, tone = BadgeTone.INFO)
                                    }
                                    Text(req.projectTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${req.customerName} • ${req.customerPhone.ifBlank { req.customerEmail }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(req.requirements, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    if (req.quotedPriceInr > 0L) {
                                        Text("Quoted: ${formatInr(req.quotedPriceInr)}", style = MaterialTheme.typography.titleSmall, color = EmeraldSuccess)
                                    }
                                    OutlinedButton(
                                        onClick = { editingQuote = req },
                                        border = BorderStroke(1.dp, BorderGlow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("Send / Update Quotation", color = IceCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- SUPPORT & REFUNDS ---
                4 -> {
                    if (tickets.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.SupportAgent, "No support tickets", "Customer support and refund requests appear here.", modifier = Modifier.widthIn(max = 760.dp))
                        }
                    } else {
                        items(tickets, key = { it.id }) { tkt ->
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(tkt.ticketTypeEnum.label, style = MaterialTheme.typography.labelMedium, color = IceCyan)
                                        StatusBadge(label = tkt.statusEnum.label, tone = if (tkt.statusEnum == TicketStatus.RESOLVED) BadgeTone.SUCCESS else BadgeTone.WARNING)
                                    }
                                    Text(tkt.subject, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${tkt.customerName} (${tkt.customerEmail})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(tkt.message, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    OutlinedButton(
                                        onClick = { editingTicket = tkt },
                                        border = BorderStroke(1.dp, BorderGlow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("Reply / Update Status", color = IceCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- CUSTOMERS ---
                5 -> {
                    if (users.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.Group, "No customers yet", "Registered customers appear here automatically.", modifier = Modifier.widthIn(max = 760.dp))
                        }
                    } else {
                        items(users, key = { it.userId.ifBlank { it.id } }) { u ->
                            Surface(
                                color = SurfaceNavy,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = IceCyan)
                                    if (u.phone.isNotBlank() || u.company.isNotBlank()) {
                                        Text("${u.phone} ${u.company}".trim(), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text("Joined ${formatDateShort(u.createdAt)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductEditor) {
        AdminProductEditorSheet(
            existingProduct = editingProduct,
            existingDeliverable = editingProduct?.let { deliverablesByProduct[it.id] },
            isBusy = isBusy,
            onDismiss = { showProductEditor = false },
            onSave = { existingId, title, cat, sub, desc, feat, price, pt, st, img, shots, vid, live, ver, tech, vUrl, vName, vSize, vNotes ->
                onSaveProduct(existingId, title, cat, sub, desc, feat, price, pt, st, img, shots, vid, live, ver, tech, vUrl, vName, vSize, vNotes) {
                    showProductEditor = false
                }
            },
            onDelete = { id ->
                onDeleteProduct(id) { showProductEditor = false }
            },
        )
    }

    editingOrder?.let { order ->
        val vault = deliverablesByProduct[order.productId]
        var payStatus by remember { mutableStateOf(order.paymentStatusEnum) }
        var ordStatus by remember { mutableStateOf(order.orderStatusEnum) }
        var amountStr by remember { mutableStateOf(order.amountInr.toString()) }
        var dUrl by remember { mutableStateOf(order.deliveryUrl.ifBlank { vault?.downloadUrl.orEmpty() }) }
        var dFile by remember { mutableStateOf(order.deliveryFileName.ifBlank { vault?.fileName.orEmpty() }) }
        var dNotes by remember { mutableStateOf(order.deliveryNotes.ifBlank { vault?.deliveryInstructions.orEmpty() }) }

        AlertDialog(
            onDismissRequest = { editingOrder = null },
            containerColor = MidnightBase,
            title = { Text("Verify & Deliver Order", color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("${order.receiptNumber} • ${order.productTitle}", style = MaterialTheme.typography.bodyMedium, color = IceCyan)
                    if (order.transactionRef.isNotBlank()) {
                        Text("Submitted UTR: ${order.transactionRef}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                    }
                    Text("Payment Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentStatus.entries.forEach { ps ->
                            FilterChip(selected = payStatus == ps, onClick = { payStatus = ps }, label = { Text(ps.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    Text("Order Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrderStatus.entries.forEach { os ->
                            FilterChip(selected = ordStatus == os, onClick = { ordStatus = os }, label = { Text(os.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    DarkTextField(value = amountStr, onValueChange = { amountStr = it.filter(Char::isDigit) }, label = "Amount (INR)", keyboardType = KeyboardType.Number)
                    DarkTextField(value = dUrl, onValueChange = { dUrl = it.take(1000) }, label = "Delivery Download URL (https://)")
                    DarkTextField(value = dFile, onValueChange = { dFile = it.take(200) }, label = "File Name / Label")
                    DarkTextField(value = dNotes, onValueChange = { dNotes = it.take(2000) }, label = "Delivery / Setup Instructions", singleLine = false, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrder(order.id, payStatus, ordStatus, amountStr.toLongOrNull() ?: order.amountInr, dUrl, dFile, dNotes) {
                            editingOrder = null
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Update Order") }
            },
            dismissButton = {
                TextButton(onClick = { editingOrder = null }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    editingQuote?.let { req ->
        var st by remember { mutableStateOf(if (req.statusEnum == CustomRequestStatus.OPEN) CustomRequestStatus.QUOTED else req.statusEnum) }
        var priceStr by remember { mutableStateOf(if (req.quotedPriceInr > 0L) req.quotedPriceInr.toString() else req.budgetInr.toString()) }
        var notes by remember { mutableStateOf(req.adminNotes) }
        AlertDialog(
            onDismissRequest = { editingQuote = null },
            containerColor = MidnightBase,
            title = { Text("Quotation for ${req.projectTitle}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomRequestStatus.entries.forEach { s ->
                            FilterChip(selected = st == s, onClick = { st = s }, label = { Text(s.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    DarkTextField(value = priceStr, onValueChange = { priceStr = it.filter(Char::isDigit) }, label = "Quoted Price (INR)", keyboardType = KeyboardType.Number)
                    DarkTextField(value = notes, onValueChange = { notes = it.take(2000) }, label = "Quotation Notes & Timeline", singleLine = false, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCustomRequest(req.id, st, priceStr.toLongOrNull() ?: 0L, notes) { editingQuote = null }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Save Quote") }
            },
            dismissButton = {
                TextButton(onClick = { editingQuote = null }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    editingTicket?.let { tkt ->
        var st by remember { mutableStateOf(TicketStatus.RESOLVED) }
        var reply by remember { mutableStateOf(tkt.adminReply) }
        AlertDialog(
            onDismissRequest = { editingTicket = null },
            containerColor = MidnightBase,
            title = { Text("Reply to Ticket", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tkt.subject, style = MaterialTheme.typography.titleSmall, color = IceCyan)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TicketStatus.entries.forEach { s ->
                            FilterChip(selected = st == s, onClick = { st = s }, label = { Text(s.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    DarkTextField(value = reply, onValueChange = { reply = it.take(3000) }, label = "Admin Reply", singleLine = false, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onReplyTicket(tkt.id, st, reply) { editingTicket = null } },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Send Reply") }
            },
            dismissButton = {
                TextButton(onClick = { editingTicket = null }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    if (showSettingsDialog) {
        var bName by remember { mutableStateOf(storeSettings.businessName) }
        var upiId by remember { mutableStateOf(storeSettings.upiId) }
        var payee by remember { mutableStateOf(storeSettings.upiPayeeName) }
        var email by remember { mutableStateOf(storeSettings.supportEmail) }
        var phone by remember { mutableStateOf(storeSettings.supportPhone) }
        var whatsapp by remember { mutableStateOf(storeSettings.whatsappNumber) }
        var website by remember { mutableStateOf(storeSettings.websiteUrl) }
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = MidnightBase,
            title = { Text("Store & UPI Settings", color = TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkTextField(value = bName, onValueChange = { bName = it.take(100) }, label = "Business Name")
                    DarkTextField(value = upiId, onValueChange = { upiId = it.take(100) }, label = "Merchant UPI ID", placeholder = "yourname@upi")
                    DarkTextField(value = payee, onValueChange = { payee = it.take(100) }, label = "UPI Payee Name")
                    DarkTextField(value = email, onValueChange = { email = it.take(120) }, label = "Support Email", keyboardType = KeyboardType.Email)
                    DarkTextField(value = phone, onValueChange = { phone = it.take(30) }, label = "Support Phone", keyboardType = KeyboardType.Phone)
                    DarkTextField(value = whatsapp, onValueChange = { whatsapp = it.take(30) }, label = "WhatsApp Number", keyboardType = KeyboardType.Phone)
                    DarkTextField(value = website, onValueChange = { website = it.take(300) }, label = "Website URL (https://)")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveStoreSettings(
                            StoreSettings(
                                businessName = bName,
                                upiId = upiId,
                                upiPayeeName = payee,
                                supportEmail = email,
                                supportPhone = phone,
                                whatsappNumber = whatsapp,
                                websiteUrl = website,
                            )
                        ) { showSettingsDialog = false }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Save Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }
}
