package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PricingType
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductDeliverable
import com.example.data.ProductStatus
import com.example.data.isValidHttpsOrBlank
import com.example.ui.components.DarkTextField
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductEditorSheet(
    existingProduct: Product?,
    existingDeliverable: ProductDeliverable?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    val context = LocalContext.current
    var title by remember(existingProduct?.id) { mutableStateOf(existingProduct?.title.orEmpty()) }
    var category by remember(existingProduct?.id) { mutableStateOf(existingProduct?.categoryEnum ?: ProductCategory.MOBILE_APP) }
    var subcategory by remember(existingProduct?.id) { mutableStateOf(existingProduct?.subcategory.orEmpty()) }
    var description by remember(existingProduct?.id) { mutableStateOf(existingProduct?.description.orEmpty()) }
    var featuresText by remember(existingProduct?.id) { mutableStateOf(existingProduct?.features?.joinToString("\n").orEmpty()) }
    var pricingType by remember(existingProduct?.id) { mutableStateOf(existingProduct?.pricingEnum ?: PricingType.STARTING_AT) }
    var priceText by remember(existingProduct?.id) {
        mutableStateOf(
            existingProduct?.priceInr?.takeIf { it > 0L }?.toString()
                ?: when (existingProduct?.categoryEnum ?: ProductCategory.MOBILE_APP) {
                    ProductCategory.MOBILE_APP -> "3000"
                    ProductCategory.WEBSITE -> "4000"
                    ProductCategory.GAME -> "0"
                }
        )
    }
    var status by remember(existingProduct?.id) { mutableStateOf(existingProduct?.statusEnum ?: ProductStatus.AVAILABLE) }
    var imageUrl by remember(existingProduct?.id) { mutableStateOf(existingProduct?.imageUrl.orEmpty()) }
    var screenshotsText by remember(existingProduct?.id) { mutableStateOf(existingProduct?.screenshotUrls?.joinToString("\n").orEmpty()) }
    var demoVideoUrl by remember(existingProduct?.id) { mutableStateOf(existingProduct?.demoVideoUrl.orEmpty()) }
    var liveDemoUrl by remember(existingProduct?.id) { mutableStateOf(existingProduct?.liveDemoUrl.orEmpty()) }
    var version by remember(existingProduct?.id) { mutableStateOf(existingProduct?.version.orEmpty().ifBlank { "v1.0.0" }) }
    var platformTech by remember(existingProduct?.id) { mutableStateOf(existingProduct?.platformTech.orEmpty()) }

    var vaultUrl by remember(existingDeliverable?.id, existingProduct?.id) { mutableStateOf(existingDeliverable?.downloadUrl.orEmpty()) }
    var vaultFileName by remember(existingDeliverable?.id, existingProduct?.id) { mutableStateOf(existingDeliverable?.fileName.orEmpty()) }
    var vaultFileSize by remember(existingDeliverable?.id, existingProduct?.id) { mutableStateOf(existingDeliverable?.fileSizeLabel.orEmpty()) }
    var vaultNotes by remember(existingDeliverable?.id, existingProduct?.id) { mutableStateOf(existingDeliverable?.deliveryInstructions.orEmpty()) }

    var errorText by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Storage Access Framework document picker to read APK/ZIP metadata
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val meta = queryFileMetadata(context, uri)
            if (meta.first.isNotBlank()) vaultFileName = meta.first
            if (meta.second.isNotBlank()) vaultFileSize = meta.second
        }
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
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existingProduct == null) "Add New Digital Product" else "Edit Product & Vault",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )

            Text("Category", style = MaterialTheme.typography.labelMedium, color = IceCyan)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (existingProduct == null) {
                                when (cat) {
                                    ProductCategory.MOBILE_APP -> {
                                        pricingType = PricingType.STARTING_AT
                                        priceText = "3000"
                                    }
                                    ProductCategory.WEBSITE -> {
                                        pricingType = PricingType.STARTING_AT
                                        priceText = "4000"
                                    }
                                    ProductCategory.GAME -> {
                                        pricingType = PricingType.CUSTOM
                                        priceText = "0"
                                    }
                                }
                            }
                        },
                        label = { Text(cat.shortLabel) },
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

            DarkTextField(
                value = title,
                onValueChange = { title = it.take(120); errorText = null },
                label = "Product Title",
                placeholder = "e.g., Business Billing Android App",
                modifier = Modifier.testTag("admin_product_title_input"),
            )
            DarkTextField(
                value = subcategory,
                onValueChange = { subcategory = it.take(60) },
                label = "Subcategory",
                placeholder = "Business App, E-Commerce Website, 2D Game…",
            )
            DarkTextField(
                value = description,
                onValueChange = { description = it.take(4000); errorText = null },
                label = "Description (min 10 chars)",
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.testTag("admin_product_desc_input"),
            )
            DarkTextField(
                value = featuresText,
                onValueChange = { featuresText = it },
                label = "Key Features (one per line)",
                placeholder = "Admin panel\nUPI Checkout\nFull source code",
                singleLine = false,
                minLines = 3,
            )

            Text("Pricing Type", style = MaterialTheme.typography.labelMedium, color = IceCyan)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PricingType.entries.forEach { pt ->
                    FilterChip(
                        selected = pricingType == pt,
                        onClick = { pricingType = pt },
                        label = { Text(pt.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            if (pricingType != PricingType.CUSTOM) {
                DarkTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit).take(8) },
                    label = "Price in INR (₹)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.testTag("admin_product_price_input"),
                )
            }

            Text("Listing Status", style = MaterialTheme.typography.labelMedium, color = IceCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProductStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(value = version, onValueChange = { version = it.take(40) }, label = "Version", modifier = Modifier.weight(1f))
                DarkTextField(value = platformTech, onValueChange = { platformTech = it.take(120) }, label = "Tech Stack", placeholder = "Kotlin, PHP, Unity", modifier = Modifier.weight(1.4f))
            }

            DarkTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it.take(600) },
                label = "Cover Image URL (https://, optional)",
                placeholder = "Leave blank to use default studio art",
            )
            DarkTextField(
                value = screenshotsText,
                onValueChange = { screenshotsText = it },
                label = "Screenshot HTTPS URLs (one per line)",
                singleLine = false,
                minLines = 2,
            )
            DarkTextField(value = demoVideoUrl, onValueChange = { demoVideoUrl = it.take(600) }, label = "Demo Video URL (https://, optional)")
            DarkTextField(value = liveDemoUrl, onValueChange = { liveDemoUrl = it.take(600) }, label = "Live Demo Website / Play URL (https://)")

            // Protected Deliverable Vault
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderGlow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                        Text("Protected Delivery Vault (Admin Only)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Text(
                        "Buyers cannot read this vault. Links here are copied only to verified paid orders during delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Local APK / ZIP to Fill File Info", color = IceCyan)
                    }
                    DarkTextField(
                        value = vaultUrl,
                        onValueChange = { vaultUrl = it.take(1000) },
                        label = "Direct Download HTTPS Link (APK / ZIP / Drive)",
                        placeholder = "https://...",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DarkTextField(
                            value = vaultFileName,
                            onValueChange = { vaultFileName = it.take(200) },
                            label = "File Name",
                            placeholder = "app-v1.apk",
                            modifier = Modifier.weight(1.4f),
                        )
                        DarkTextField(
                            value = vaultFileSize,
                            onValueChange = { vaultFileSize = it.take(40) },
                            label = "Size",
                            placeholder = "18 MB",
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    DarkTextField(
                        value = vaultNotes,
                        onValueChange = { vaultNotes = it.take(2000) },
                        label = "Setup / Delivery Instructions",
                        singleLine = false,
                        minLines = 2,
                    )
                    Text(
                        text = "Tip: Host your APK/ZIP on GitHub Releases, Google Drive, or your web server and paste the HTTPS link above (cloud blob storage isn't bundled in this environment).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }

            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    val cleanPrice = if (pricingType == PricingType.CUSTOM) 0L else (priceText.toLongOrNull() ?: 0L)
                    when {
                        cleanTitle.length < 2 -> errorText = "Product title must be at least 2 characters."
                        cleanDesc.length < 10 -> errorText = "Description must be at least 10 characters."
                        !isValidHttpsOrBlank(imageUrl) -> errorText = "Cover image URL must start with https://"
                        !isValidHttpsOrBlank(demoVideoUrl) -> errorText = "Demo video URL must start with https://"
                        !isValidHttpsOrBlank(liveDemoUrl) -> errorText = "Live demo URL must start with https://"
                        !isValidHttpsOrBlank(vaultUrl) -> errorText = "Download URL must start with https://"
                        else -> onSave(
                            existingProduct?.id,
                            cleanTitle,
                            category,
                            subcategory,
                            cleanDesc,
                            featuresText.lines(),
                            cleanPrice,
                            pricingType,
                            status,
                            imageUrl,
                            screenshotsText.lines(),
                            demoVideoUrl,
                            liveDemoUrl,
                            version,
                            platformTech,
                            vaultUrl,
                            vaultFileName,
                            vaultFileSize,
                            vaultNotes,
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_product_button"),
            ) {
                Text(if (existingProduct == null) "Publish Product" else "Save Changes", fontWeight = FontWeight.Bold)
            }

            if (existingProduct != null && onDelete != null) {
                TextButton(
                    onClick = { onDelete(existingProduct.id) },
                    enabled = !isBusy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Product", color = CrimsonError)
                }
            }
        }
    }
}

private fun queryFileMetadata(context: Context, uri: Uri): Pair<String, String> {
    var name = ""
    var sizeBytes = -1L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx).orEmpty()
                if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
            }
        }
    } catch (_: Exception) {
        return "" to ""
    }
    val sizeLabel = if (sizeBytes > 0L) {
        val mb = sizeBytes / (1024.0 * 1024.0)
        if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
        else "${(sizeBytes / 1024.0).toInt().coerceAtLeast(1)} KB"
    } else ""
    return name to sizeLabel
}
