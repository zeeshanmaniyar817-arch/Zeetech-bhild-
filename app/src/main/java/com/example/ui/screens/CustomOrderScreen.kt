package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomCategory
import com.example.data.CustomRequest
import com.example.data.CustomRequestStatus
import com.example.data.ProductCategory
import com.example.data.formatInr
import com.example.ui.components.BadgeTone
import com.example.ui.components.DarkTextField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDateShort
import com.example.ui.state.UiState
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IceCyan
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CustomOrderScreen(
    preselectedCategory: ProductCategory?,
    requestsState: UiState<List<CustomRequest>>,
    isBusy: Boolean,
    defaultPhone: String,
    onSubmitRequest: (String, CustomCategory, String, String, Long, Long, () -> Unit) -> Unit,
    onRespondToQuote: (String, Boolean) -> Unit,
) {
    var category by rememberSaveable { mutableStateOf(CustomCategory.MOBILE_APP.name) }
    var projectTitle by rememberSaveable { mutableStateOf("") }
    var requirements by rememberSaveable { mutableStateOf("") }
    var budgetInput by rememberSaveable { mutableStateOf("") }
    var timelineInput by rememberSaveable { mutableStateOf("14") }
    var phoneInput by rememberSaveable { mutableStateOf(defaultPhone) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedCategory) {
        when (preselectedCategory) {
            ProductCategory.MOBILE_APP -> category = CustomCategory.MOBILE_APP.name
            ProductCategory.WEBSITE -> category = CustomCategory.WEBSITE.name
            ProductCategory.GAME -> category = CustomCategory.GAME.name
            null -> Unit
        }
    }

    LaunchedEffect(defaultPhone) {
        if (phoneInput.isBlank() && defaultPhone.isNotBlank()) phoneInput = defaultPhone
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Custom Development", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "Describe your app, website, game, or feature modification to receive an official quotation from Zeeshan Digital Hub.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Request Form Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(title = "New Project Brief", subtitle = "Apps from ₹3,000 • Websites from ₹4,000 • Games custom")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CustomCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat.name,
                                onClick = { category = cat.name },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SapphirePrimary.copy(alpha = 0.28f),
                                    selectedLabelColor = IceCyan,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary,
                                ),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    DarkTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it.take(120); validationError = null },
                        label = "Project Title",
                        placeholder = "e.g., School Management App & Portal",
                        modifier = Modifier.testTag("custom_title_input"),
                    )

                    DarkTextField(
                        value = requirements,
                        onValueChange = { requirements = it.take(4000); validationError = null },
                        label = "Requirements & Features",
                        placeholder = "Describe screens, features, login, payment gateway, admin panel…",
                        singleLine = false,
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.testTag("custom_requirements_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DarkTextField(
                            value = budgetInput,
                            onValueChange = { budgetInput = it.filter(Char::isDigit).take(8) },
                            label = "Est. Budget (₹)",
                            placeholder = "5000",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        DarkTextField(
                            value = timelineInput,
                            onValueChange = { timelineInput = it.filter(Char::isDigit).take(3) },
                            label = "Timeline (Days)",
                            placeholder = "14",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DarkTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.take(20) },
                        label = "Phone / WhatsApp (Optional)",
                        placeholder = "+91 9XXXXXXXXX",
                        keyboardType = KeyboardType.Phone,
                    )

                    validationError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    }

                    Button(
                        onClick = {
                            val title = projectTitle.trim()
                            val req = requirements.trim()
                            when {
                                title.length < 3 -> validationError = "Enter a project title (at least 3 characters)."
                                req.length < 10 -> validationError = "Describe your requirements (at least 10 characters)."
                                else -> {
                                    onSubmitRequest(
                                        phoneInput,
                                        CustomCategory.fromRaw(category),
                                        title,
                                        req,
                                        budgetInput.toLongOrNull() ?: 0L,
                                        timelineInput.toLongOrNull() ?: 0L,
                                    ) {
                                        projectTitle = ""
                                        requirements = ""
                                        budgetInput = ""
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_custom_request_button"),
                    ) {
                        Text("Submit Custom Order Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // My Requests List
        item {
            SectionHeader(
                title = "My Custom Requests & Quotes",
                subtitle = "Accept or decline quotations sent by the admin",
                modifier = Modifier.widthIn(max = 720.dp),
            )
        }

        when (requestsState) {
            is UiState.Loading -> item {
                CircularProgressIndicator(color = IceCyan)
            }
            is UiState.Error -> item {
                EmptyStateCard(
                    icon = Icons.Rounded.Build,
                    title = "Couldn't load requests",
                    message = requestsState.message,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
            is UiState.Success -> {
                if (requestsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.DesignServices,
                            title = "No custom requests yet",
                            message = "Submit a project brief above and your official quote will appear here.",
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                } else {
                    items(requestsState.data, key = { it.id }) { req ->
                        CustomRequestCard(
                            request = req,
                            isBusy = isBusy,
                            onAccept = { onRespondToQuote(req.id, true) },
                            onDecline = { onRespondToQuote(req.id, false) },
                            modifier = Modifier.widthIn(max = 720.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomRequestCard(
    request: CustomRequest,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = when (request.statusEnum) {
        CustomRequestStatus.OPEN -> BadgeTone.INFO
        CustomRequestStatus.QUOTED -> BadgeTone.WARNING
        CustomRequestStatus.ACCEPTED, CustomRequestStatus.COMPLETED -> BadgeTone.SUCCESS
        CustomRequestStatus.IN_PROGRESS -> BadgeTone.INFO
        CustomRequestStatus.DECLINED -> BadgeTone.ERROR
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceNavy,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (request.statusEnum == CustomRequestStatus.QUOTED) IceCyan.copy(alpha = 0.6f) else BorderSubtle),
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
                Text(request.categoryEnum.label, style = MaterialTheme.typography.labelMedium, color = IceCyan)
                StatusBadge(label = request.statusEnum.label, tone = tone)
            }
            Text(request.projectTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(request.requirements, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (request.budgetInr > 0) "Your Budget: ${formatInr(request.budgetInr)}" else "Budget: Flexible",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                Text(
                    text = formatDateShort(request.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }

            if (request.quotedPriceInr > 0L || request.adminNotes.isNotBlank()) {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderGlow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Admin Quotation", style = MaterialTheme.typography.labelMedium, color = IceCyan)
                        if (request.quotedPriceInr > 0L) {
                            Text(
                                text = formatInr(request.quotedPriceInr),
                                style = MaterialTheme.typography.headlineMedium,
                                color = EmeraldSuccess,
                            )
                        }
                        if (request.adminNotes.isNotBlank()) {
                            Text(request.adminNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            if (request.statusEnum == CustomRequestStatus.QUOTED) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Decline", color = CrimsonError)
                    }
                    Button(
                        onClick = onAccept,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Accept Quote", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
