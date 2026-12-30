package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.StoreSettings
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.TicketType
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.BadgeTone
import com.example.ui.components.DarkTextField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDateShort
import com.example.ui.components.formatDateTime
import com.example.ui.components.launchUpiIntent
import com.example.ui.components.openHttpsUrl
import com.example.ui.state.UiState
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AccountScreen(
    profileState: UiState<UserProfile?>,
    ordersState: UiState<List<Order>>,
    ticketsState: UiState<List<SupportTicket>>,
    storeSettings: StoreSettings,
    fallbackName: String,
    fallbackEmail: String,
    fallbackPhoto: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onUpdateProfile: (String, String, String, () -> Unit) -> Unit,
    onSubmitOrderUtr: (String, PaymentMethod, String, () -> Unit) -> Unit,
    onCreateTicket: (String, TicketType, String, String, () -> Unit) -> Unit,
    onCloseTicket: (String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Purchases, 1 = Payments, 2 = Support
    var showEditProfile by remember { mutableStateOf(false) }
    var showNewTicket by remember { mutableStateOf(false) }
    var ticketOrderIdPrefill by remember { mutableStateOf("") }
    var utrDialogOrder by remember { mutableStateOf<Order?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val email = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Profile Header Card
        item {
            Surface(
                color = SurfaceNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated)
                                .border(1.5.dp, IceCyan.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val photo = profile?.photoUrl?.ifBlank { fallbackPhoto } ?: fallbackPhoto
                            if (photo.startsWith("https://")) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = IceCyan, modifier = Modifier.size(28.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (isAdmin) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(label = "Store Admin", tone = BadgeTone.INFO)
                            }
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = IceCyan)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isAdmin) {
                            Button(
                                onClick = onOpenAdminDashboard,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_admin_panel_button"),
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Admin Panel", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderGlow),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out", color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Sub-navigation Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("My Purchases (${orders.size})", "Payment History", "Support (${tickets.size})").forEachIndexed { idx, label ->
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
        }

        when (activeTab) {
            0 -> when (ordersState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = IceCyan) }
                is UiState.Error -> item {
                    EmptyStateCard(Icons.Rounded.ShoppingBag, "Error loading orders", ordersState.message, modifier = Modifier.widthIn(max = 720.dp))
                }
                is UiState.Success -> if (orders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ShoppingBag,
                            title = "No purchases yet",
                            message = "Your purchased apps, websites, games, and protected download links will appear here.",
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            storeSettings = storeSettings,
                            onSubmitUtr = { utrDialogOrder = order },
                            onDownload = { openHttpsUrl(context, order.deliveryUrl) },
                            onRequestHelp = {
                                ticketOrderIdPrefill = order.id
                                showNewTicket = true
                            },
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                }
            }

            1 -> if (orders.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No payment receipts yet",
                        message = "Receipts and verified payment history appear here automatically as orders are placed.",
                        modifier = Modifier.widthIn(max = 720.dp),
                    )
                }
            } else {
                items(orders, key = { "pay_${it.id}" }) { order ->
                    PaymentReceiptCard(order = order, modifier = Modifier.widthIn(max = 720.dp))
                }
            }

            2 -> {
                item {
                    Button(
                        onClick = { ticketOrderIdPrefill = ""; showNewTicket = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .height(50.dp)
                            .testTag("new_support_ticket_button"),
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("New Support / Refund Request", fontWeight = FontWeight.Bold)
                    }
                }
                when (ticketsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = IceCyan) }
                    is UiState.Error -> item {
                        EmptyStateCard(Icons.Rounded.SupportAgent, "Error loading tickets", ticketsState.message, modifier = Modifier.widthIn(max = 720.dp))
                    }
                    is UiState.Success -> if (tickets.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.SupportAgent,
                                title = "No support tickets",
                                message = "Need installation help, website setup assistance, or a refund review? Submit a ticket anytime.",
                                modifier = Modifier.widthIn(max = 720.dp),
                            )
                        }
                    } else {
                        items(tickets, key = { it.id }) { ticket ->
                            SupportTicketCard(
                                ticket = ticket,
                                isBusy = isBusy,
                                onClose = { onCloseTicket(ticket.id) },
                                modifier = Modifier.widthIn(max = 720.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(displayName) }
        var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
        var company by remember { mutableStateOf(profile?.company.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            containerColor = MidnightBase,
            title = { Text("Edit Profile", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkTextField(value = name, onValueChange = { name = it.take(80) }, label = "Full Name")
                    DarkTextField(value = phone, onValueChange = { phone = it.take(20) }, label = "Phone / WhatsApp", keyboardType = KeyboardType.Phone)
                    DarkTextField(value = company, onValueChange = { company = it.take(100) }, label = "Business / College")
                }
            },
            confirmButton = {
                Button(
                    onClick = { onUpdateProfile(name, phone, company) { showEditProfile = false } },
                    enabled = !isBusy && name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    utrDialogOrder?.let { order ->
        var method by remember { mutableStateOf(order.paymentMethodEnum) }
        var utr by remember { mutableStateOf(order.transactionRef) }
        AlertDialog(
            onDismissRequest = { utrDialogOrder = null },
            containerColor = MidnightBase,
            title = { Text("Submit Payment Reference", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${order.productTitle} • ${formatInr(order.amountInr)}", style = MaterialTheme.typography.bodyMedium, color = IceCyan)
                    if (storeSettings.upiId.isNotBlank() && order.amountInr > 0L) {
                        OutlinedButton(
                            onClick = {
                                launchUpiIntent(context, storeSettings.upiId, storeSettings.upiPayeeName, order.amountInr, "ZDH ${order.receiptNumber}")
                            },
                            border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = IceCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pay via UPI App", color = IceCyan)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(m.label) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                    DarkTextField(
                        value = utr,
                        onValueChange = { utr = it.take(100) },
                        label = "UTR / Reference ID",
                        placeholder = "Min 6 characters",
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSubmitOrderUtr(order.id, method, utr) { utrDialogOrder = null } },
                    enabled = !isBusy && utr.trim().length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Submit for Review") }
            },
            dismissButton = {
                TextButton(onClick = { utrDialogOrder = null }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    if (showNewTicket) {
        var ticketType by remember { mutableStateOf(TicketType.SUPPORT) }
        var orderId by remember { mutableStateOf(ticketOrderIdPrefill) }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewTicket = false },
            containerColor = MidnightBase,
            title = { Text("Support / Refund Request", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TicketType.entries.forEach { t ->
                            FilterChip(
                                selected = ticketType == t,
                                onClick = { ticketType = t },
                                label = { Text(t.label) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                    DarkTextField(value = orderId, onValueChange = { orderId = it.take(128) }, label = "Order ID (Optional)")
                    DarkTextField(value = subject, onValueChange = { subject = it.take(120) }, label = "Subject")
                    DarkTextField(
                        value = message,
                        onValueChange = { message = it.take(3000) },
                        label = "Describe your issue",
                        singleLine = false,
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onCreateTicket(orderId, ticketType, subject, message) { showNewTicket = false } },
                    enabled = !isBusy && subject.trim().length >= 3 && message.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showNewTicket = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun OrderCard(
    order: Order,
    storeSettings: StoreSettings,
    onSubmitUtr: () -> Unit,
    onDownload: () -> Unit,
    onRequestHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val orderTone = when (order.orderStatusEnum) {
        OrderStatus.DELIVERED, OrderStatus.CONFIRMED -> BadgeTone.SUCCESS
        OrderStatus.UNDER_REVIEW, OrderStatus.AWAITING_PAYMENT -> BadgeTone.WARNING
        OrderStatus.REFUNDED, OrderStatus.CANCELLED -> BadgeTone.ERROR
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceNavy,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (order.deliveryUrl.isNotBlank()) EmeraldSuccess.copy(alpha = 0.5f) else BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(order.receiptNumber, style = MaterialTheme.typography.labelSmall, color = IceCyan)
                StatusBadge(label = order.orderStatusEnum.label, tone = orderTone)
            }
            Text(order.productTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (order.amountInr > 0L) formatInr(order.amountInr) else "Pending Quote",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceCyan,
                )
                Text(formatDateShort(order.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            if (order.transactionRef.isNotBlank()) {
                Text("UTR / Ref: ${order.transactionRef}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }

            if (order.deliveryUrl.isNotBlank() || order.deliveryNotes.isNotBlank()) {
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Delivered Product", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess)
                        if (order.deliveryFileName.isNotBlank()) {
                            Text(order.deliveryFileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        if (order.deliveryNotes.isNotBlank()) {
                            Text(order.deliveryNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        if (order.deliveryUrl.isNotBlank()) {
                            Button(
                                onClick = onDownload,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Direct Download File", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (order.orderStatusEnum == OrderStatus.AWAITING_PAYMENT || order.orderStatusEnum == OrderStatus.UNDER_REVIEW) {
                    Button(
                        onClick = onSubmitUtr,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(if (order.transactionRef.isBlank()) "Pay / Add UTR" else "Update UTR", maxLines = 1)
                    }
                    if (storeSettings.upiId.isNotBlank() && order.amountInr > 0L) {
                        OutlinedButton(
                            onClick = {
                                launchUpiIntent(context, storeSettings.upiId, storeSettings.upiPayeeName, order.amountInr, order.receiptNumber)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderGlow),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("UPI", color = IceCyan)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onRequestHelp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Help / Refund", color = TextSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PaymentReceiptCard(order: Order, modifier: Modifier = Modifier) {
    val payTone = when (order.paymentStatusEnum) {
        PaymentStatus.VERIFIED -> BadgeTone.SUCCESS
        PaymentStatus.SUBMITTED, PaymentStatus.PENDING_VERIFICATION -> BadgeTone.WARNING
        PaymentStatus.REJECTED, PaymentStatus.REFUNDED -> BadgeTone.ERROR
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Receipt ${order.receiptNumber}", style = MaterialTheme.typography.labelSmall, color = IceCyan)
                StatusBadge(label = order.paymentStatusEnum.label, tone = payTone)
            }
            Text(order.productTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${order.paymentMethodEnum.label} • ${formatInr(order.amountInr)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(formatDateTime(order.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            if (order.transactionRef.isNotBlank()) {
                Text("Ref: ${order.transactionRef}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

@Composable
private fun SupportTicketCard(
    ticket: SupportTicket,
    isBusy: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = when (ticket.statusEnum) {
        TicketStatus.OPEN -> BadgeTone.WARNING
        TicketStatus.IN_PROGRESS -> BadgeTone.INFO
        TicketStatus.RESOLVED -> BadgeTone.SUCCESS
        TicketStatus.CLOSED -> BadgeTone.NEUTRAL
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(ticket.ticketTypeEnum.label, style = MaterialTheme.typography.labelMedium, color = IceCyan)
                StatusBadge(label = ticket.statusEnum.label, tone = tone)
            }
            Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(ticket.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (ticket.adminReply.isNotBlank()) {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Admin Reply", style = MaterialTheme.typography.labelSmall, color = IceCyan)
                        Text(ticket.adminReply, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
            if (ticket.statusEnum != TicketStatus.CLOSED) {
                TextButton(
                    onClick = onClose,
                    enabled = !isBusy,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Close Ticket", color = CrimsonError)
                }
            }
        }
    }
}
