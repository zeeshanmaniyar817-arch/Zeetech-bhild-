package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DesignServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreSettings
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CustomOrderScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.auth.FirebaseUser

private enum class TopTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    STORE("Store", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    CUSTOM("Custom", Icons.Rounded.DesignServices, Icons.Outlined.DesignServices),
    ACCOUNT("Account", Icons.Rounded.Person, Icons.Outlined.Person),
}

@Composable
fun MainAppScreen(
    viewModel: MarketplaceViewModel,
    currentUser: FirebaseUser,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val myRequestsState by viewModel.myCustomRequestsState.collectAsStateWithLifecycle()
    val myTicketsState by viewModel.myTicketsState.collectAsStateWithLifecycle()
    val storeSettingsState by viewModel.storeSettingsState.collectAsStateWithLifecycle()
    val allOrdersState by viewModel.allOrdersState.collectAsStateWithLifecycle()
    val allRequestsState by viewModel.allCustomRequestsState.collectAsStateWithLifecycle()
    val allTicketsState by viewModel.allTicketsState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val deliverablesState by viewModel.deliverablesState.collectAsStateWithLifecycle()
    val adminStats by viewModel.adminStats.collectAsStateWithLifecycle()

    val storeSettings = (storeSettingsState as? UiState.Success)?.data ?: StoreSettings()
    val userProfile = (profileState as? UiState.Success)?.data

    var currentTab by remember { mutableStateOf(TopTab.STORE) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var openCheckoutForProduct by remember { mutableStateOf(false) }
    var preselectedCustomCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var openAdminNewProduct by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Sub-screen overlays with clean BackHandler navigation
    if (showAdminScreen && isAdmin) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding)) {
                AdminScreen(
                    stats = adminStats,
                    productsState = productsState,
                    deliverablesState = deliverablesState,
                    ordersState = allOrdersState,
                    requestsState = allRequestsState,
                    ticketsState = allTicketsState,
                    usersState = allUsersState,
                    storeSettings = storeSettings,
                    isBusy = isBusy,
                    openNewProductInitially = openAdminNewProduct,
                    onBack = {
                        showAdminScreen = false
                        openAdminNewProduct = false
                    },
                    onSaveProduct = viewModel::saveProductWithVault,
                    onDeleteProduct = viewModel::deleteProduct,
                    onUpdateOrder = viewModel::adminUpdateOrder,
                    onUpdateCustomRequest = viewModel::adminUpdateCustomRequest,
                    onReplyTicket = viewModel::adminReplyTicket,
                    onSaveStoreSettings = viewModel::saveStoreSettings,
                )
            }
        }
        return
    }

    selectedProduct?.let { prod ->
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding)) {
                ProductDetailScreen(
                    product = prod,
                    storeSettings = storeSettings,
                    isBusy = isBusy,
                    openCheckoutInitially = openCheckoutForProduct,
                    onBack = {
                        selectedProduct = null
                        openCheckoutForProduct = false
                    },
                    onCustomOrder = {
                        preselectedCustomCategory = prod.categoryEnum
                        selectedProduct = null
                        openCheckoutForProduct = false
                        currentTab = TopTab.CUSTOM
                    },
                    onPlaceOrder = { method, utr, customAmount ->
                        viewModel.placeOrder(prod, method, utr, customAmount) {
                            selectedProduct = null
                            openCheckoutForProduct = false
                            currentTab = TopTab.ACCOUNT
                        }
                    },
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MidnightBase,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = IceCyan,
                                    selectedTextColor = IceCyan,
                                    indicatorColor = SapphirePrimary.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MidnightBase,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = IceCyan,
                                    selectedTextColor = IceCyan,
                                    indicatorColor = SurfaceElevated,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        TopTab.STORE -> HomeScreen(
                            productsState = productsState,
                            isAdmin = isAdmin,
                            onProductClick = {
                                openCheckoutForProduct = false
                                selectedProduct = it
                            },
                            onBuyClick = {
                                openCheckoutForProduct = true
                                selectedProduct = it
                            },
                            onOpenCustomOrder = { cat ->
                                preselectedCustomCategory = cat
                                currentTab = TopTab.CUSTOM
                            },
                            onOpenAdminAddProduct = {
                                openAdminNewProduct = true
                                showAdminScreen = true
                            },
                            onOpenAdminDashboard = {
                                openAdminNewProduct = false
                                showAdminScreen = true
                            },
                        )

                        TopTab.CUSTOM -> CustomOrderScreen(
                            preselectedCategory = preselectedCustomCategory,
                            requestsState = myRequestsState,
                            isBusy = isBusy,
                            defaultPhone = userProfile?.phone.orEmpty(),
                            onSubmitRequest = viewModel::submitCustomRequest,
                            onRespondToQuote = viewModel::respondToQuote,
                        )

                        TopTab.ACCOUNT -> AccountScreen(
                            profileState = profileState,
                            ordersState = myOrdersState,
                            ticketsState = myTicketsState,
                            storeSettings = storeSettings,
                            fallbackName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Customer",
                            fallbackEmail = currentUser.email.orEmpty(),
                            fallbackPhoto = currentUser.photoUrl?.toString().orEmpty(),
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onUpdateProfile = viewModel::updateProfile,
                            onSubmitOrderUtr = viewModel::submitPaymentReference,
                            onCreateTicket = viewModel::submitSupportTicket,
                            onCloseTicket = viewModel::closeTicket,
                            onOpenAdminDashboard = {
                                openAdminNewProduct = false
                                showAdminScreen = true
                            },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                        )
                    }
                }
            }
        }
    }
}
