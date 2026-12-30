package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.PaymentMethod
import com.example.data.PricingType
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.data.StoreSettings
import com.example.data.formatInr
import com.example.ui.components.BadgeTone
import com.example.ui.components.DarkTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.categoryDrawable
import com.example.ui.components.launchUpiIntent
import com.example.ui.components.openHttpsUrl
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    storeSettings: StoreSettings,
    isBusy: Boolean,
    openCheckoutInitially: Boolean = false,
    onBack: () -> Unit,
    onCustomOrder: () -> Unit,
    onPlaceOrder: (PaymentMethod, String, Long?) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCheckout by remember(product.id, openCheckoutInitially) { mutableStateOf(openCheckoutInitially) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                // Hero Cover Image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .background(SurfaceElevated),
                ) {
                    val fallbackRes = categoryDrawable(product.categoryEnum)
                    val previewPainter = if (androidx.compose.ui.platform.LocalInspectionMode.current) {
                        painterResource(fallbackRes)
                    } else null
                    AsyncImage(
                        model = product.imageUrl.ifBlank { fallbackRes },
                        contentDescription = product.title,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.65f),
                                        Color.Transparent,
                                        ObsidianBlack.copy(alpha = 0.9f),
                                    )
                                )
                            )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(ObsidianBlack.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                        )
                    }
                    StatusBadge(
                        label = product.statusEnum.label,
                        tone = when (product.statusEnum) {
                            ProductStatus.AVAILABLE -> BadgeTone.SUCCESS
                            ProductStatus.SOLD -> BadgeTone.ERROR
                            ProductStatus.DRAFT -> BadgeTone.WARNING
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp),
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${product.categoryEnum.label} • ${product.subcategory}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceCyan,
                        )
                        Text(
                            text = product.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = product.formattedPrice(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IceCyan,
                            )
                            if (product.version.isNotBlank()) {
                                StatusBadge(label = product.version, tone = BadgeTone.INFO)
                            }
                        }
                        if (product.platformTech.isNotBlank()) {
                            Text(
                                text = "Tech Stack: ${product.platformTech}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    // Demo Links
                    if (product.demoVideoUrl.isNotBlank() || product.liveDemoUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (product.demoVideoUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openHttpsUrl(context, product.demoVideoUrl) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderGlow),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Demo Video", color = TextPrimary)
                                }
                            }
                            if (product.liveDemoUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openHttpsUrl(context, product.liveDemoUrl) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderGlow),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Language, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Live Demo", color = TextPrimary)
                                }
                            }
                        }
                    }

                    // Screenshots
                    if (product.screenshotUrls.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Screenshots", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                product.screenshotUrls.forEachIndexed { idx, url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Screenshot ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                                    )
                                }
                            }
                        }
                    }

                    // Description
                    Surface(
                        color = SurfaceNavy,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("About This Product", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(product.description, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        }
                    }

                    // Features
                    if (product.features.isNotEmpty()) {
                        Surface(
                            color = SurfaceNavy,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("What's Included", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                product.features.forEach { feature ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(feature, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // Protected Delivery Notice
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, BorderGlow.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = IceCyan, modifier = Modifier.size(22.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Protected Digital Delivery", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Download links (APK / source ZIP) and website setup details unlock exclusively in your Account → My Purchases once your payment reference is verified by Admin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Purchase Bar
        Surface(
            color = MidnightBase,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onCustomOrder,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Custom Order", color = TextPrimary, maxLines = 1)
                }
                Button(
                    onClick = {
                        if (product.statusEnum == ProductStatus.AVAILABLE) {
                            showCheckout = true
                        } else {
                            onCustomOrder()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("detail_buy_now_button"),
                ) {
                    Text(
                        text = if (product.statusEnum == ProductStatus.AVAILABLE) "Buy Now" else "Request Similar",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (showCheckout) {
        CheckoutSheet(
            product = product,
            storeSettings = storeSettings,
            isBusy = isBusy,
            onDismiss = { showCheckout = false },
            onConfirmOrder = { method, utr, customAmount ->
                onPlaceOrder(method, utr, customAmount)
                showCheckout = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    product: Product,
    storeSettings: StoreSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmOrder: (PaymentMethod, String, Long?) -> Unit,
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var utrInput by remember { mutableStateOf("") }
    var customAmountInput by remember {
        mutableStateOf(if (product.priceInr > 0L) product.priceInr.toString() else "")
    }
    val parsedAmount = if (product.pricingEnum == PricingType.CUSTOM) {
        customAmountInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
    } else {
        product.priceInr
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MidnightBase,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldSuccess)
                Text("Secure Order Checkout", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleMedium,
                color = IceCyan,
            )

            // Amount summary
            Surface(
                color = SurfaceNavy,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Payable Amount", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    Text(
                        text = if (parsedAmount > 0L) formatInr(parsedAmount) else "Set Quote",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceCyan,
                    )
                }
            }

            if (product.pricingEnum == PricingType.CUSTOM) {
                DarkTextField(
                    value = customAmountInput,
                    onValueChange = { customAmountInput = it.filter(Char::isDigit) },
                    label = "Agreed Custom Amount (INR)",
                    placeholder = "Enter quoted amount if agreed",
                    keyboardType = KeyboardType.Number,
                )
            }

            // Payment Method Selection
            Text("Payment Method", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SapphirePrimary.copy(alpha = 0.25f),
                            selectedLabelColor = IceCyan,
                            containerColor = SurfaceNavy,
                            labelColor = TextSecondary,
                        ),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            // Real UPI details from Firestore StoreSettings
            if (selectedMethod == PaymentMethod.UPI) {
                if (storeSettings.upiId.isNotBlank()) {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderGlow),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Official UPI ID", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    Text(storeSettings.upiId, style = MaterialTheme.typography.titleMedium, color = IceCyan)
                                    Text(storeSettings.upiPayeeName, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("UPI ID", storeSettings.upiId))
                                        Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UPI ID", tint = IceCyan)
                                }
                            }
                            if (parsedAmount > 0L) {
                                Button(
                                    onClick = {
                                        launchUpiIntent(
                                            context = context,
                                            upiId = storeSettings.upiId,
                                            payeeName = storeSettings.upiPayeeName,
                                            amountInr = parsedAmount,
                                            note = "ZDH: ${product.title}",
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceNavy),
                                    border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open UPI App (GPay / PhonePe / Paytm)", color = IceCyan)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Merchant UPI ID is not configured yet. You can still place this order now and complete payment once the Admin updates payment details in Store Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            } else {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Place your order to receive payment instructions from Zeeshan Digital Hub (${storeSettings.supportEmail.ifBlank { "via Support" }}). After paying, submit your transaction reference below or from Account → My Purchases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            DarkTextField(
                value = utrInput,
                onValueChange = { utrInput = it.take(100) },
                label = "UTR / Transaction Reference (Optional now)",
                placeholder = "12-digit UPI UTR or gateway reference ID",
            )

            Text(
                text = "No auto-confirmation is simulated. Admin manually verifies every real payment reference before unlocking protected downloads.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )

            Button(
                onClick = { onConfirmOrder(selectedMethod, utrInput, if (product.pricingEnum == PricingType.CUSTOM) parsedAmount else null) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("checkout_confirm_order_button"),
            ) {
                Text(
                    text = if (utrInput.trim().length >= 6) "Place Order & Submit Reference" else "Create Order (Pay Later / Verify)",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
