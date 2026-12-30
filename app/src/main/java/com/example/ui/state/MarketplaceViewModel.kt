package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomCategory
import com.example.data.CustomRequest
import com.example.data.CustomRequestStatus
import com.example.data.MarketplaceRepository
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.PricingType
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductDeliverable
import com.example.data.ProductStatus
import com.example.data.StoreSettings
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.TicketType
import com.example.data.UserProfile
import com.example.data.friendlyErrorMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AdminDashboardStats(
    val verifiedRevenueInr: Long = 0L,
    val totalOrders: Int = 0,
    val pendingVerificationCount: Int = 0,
    val deliveredCount: Int = 0,
    val openCustomRequestsCount: Int = 0,
    val openTicketsCount: Int = 0,
    val customerCount: Int = 0,
    val revenueByCategory: Map<ProductCategory, Long> = emptyMap(),
)

class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    val currentUserId: String,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser)
            _isAdmin.value = repository.checkIsAdmin(currentUser)
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(UiState.Error(friendlyErrorMessage(rootError).ifBlank { fallback }))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId)
            .toUiState("products", "Failed to load products.")

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("userProfile", "Failed to load profile.")

    val myOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeMyOrders(currentUserId)
            .toUiState("myOrders", "Failed to load your orders.")

    val myCustomRequestsState: StateFlow<UiState<List<CustomRequest>>> =
        repository.observeMyCustomRequests(currentUserId)
            .toUiState("myCustomRequests", "Failed to load custom requests.")

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMyTickets(currentUserId)
            .toUiState("myTickets", "Failed to load support tickets.")

    val storeSettingsState: StateFlow<UiState<StoreSettings>> =
        repository.observeStoreSettings(currentUserId)
            .toUiState("storeSettings", "Failed to load store settings.")

    // Admin-only streams gated behind _isAdmin so non-admin clients never trigger PERMISSION_DENIED
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val allOrdersState: StateFlow<UiState<List<Order>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllOrders(currentUserId) else flowOf(emptyList())
        }.toUiState("allOrders", "Failed to load orders.")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val allCustomRequestsState: StateFlow<UiState<List<CustomRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllCustomRequests(currentUserId) else flowOf(emptyList())
        }.toUiState("allCustomRequests", "Failed to load custom requests.")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val allTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllTickets(currentUserId) else flowOf(emptyList())
        }.toUiState("allTickets", "Failed to load support tickets.")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllUsers(currentUserId) else flowOf(emptyList())
        }.toUiState("allUsers", "Failed to load customers.")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val deliverablesState: StateFlow<UiState<List<ProductDeliverable>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeDeliverables(currentUserId) else flowOf(emptyList())
        }.toUiState("deliverables", "Failed to load deliverable vault.")

    val adminStats: StateFlow<AdminDashboardStats> = combine(
        allOrdersState,
        allCustomRequestsState,
        allTicketsState,
        allUsersState,
    ) { ordersUi, requestsUi, ticketsUi, usersUi ->
        val orders = (ordersUi as? UiState.Success)?.data.orEmpty()
        val requests = (requestsUi as? UiState.Success)?.data.orEmpty()
        val tickets = (ticketsUi as? UiState.Success)?.data.orEmpty()
        val users = (usersUi as? UiState.Success)?.data.orEmpty()

        val verified = orders.filter {
            it.paymentStatusEnum == PaymentStatus.VERIFIED && it.orderStatusEnum != OrderStatus.REFUNDED
        }
        val byCat = ProductCategory.entries.associateWith { cat ->
            verified.filter { it.categoryEnum == cat }.sumOf { it.amountInr }
        }
        AdminDashboardStats(
            verifiedRevenueInr = verified.sumOf { it.amountInr },
            totalOrders = orders.size,
            pendingVerificationCount = orders.count {
                it.paymentStatusEnum == PaymentStatus.SUBMITTED || it.orderStatusEnum == OrderStatus.UNDER_REVIEW
            },
            deliveredCount = orders.count { it.orderStatusEnum == OrderStatus.DELIVERED },
            openCustomRequestsCount = requests.count {
                it.statusEnum == CustomRequestStatus.OPEN || it.statusEnum == CustomRequestStatus.ACCEPTED
            },
            openTicketsCount = tickets.count {
                it.statusEnum == TicketStatus.OPEN || it.statusEnum == TicketStatus.IN_PROGRESS
            },
            customerCount = users.size,
            revenueByCategory = byCat,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AdminDashboardStats(),
    )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(message: String) {
        _feedbackMessage.value = message
    }

    private fun currentDisplayName(): String =
        (userProfileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.email?.substringBefore("@")
            ?: "Customer"

    private fun currentEmail(): String =
        (userProfileState.value as? UiState.Success)?.data?.email?.takeIf { it.isNotBlank() }
            ?: currentUser.email.orEmpty()

    private inline fun runAction(
        successMessage: String,
        crossinline onDone: () -> Unit = {},
        crossinline block: suspend () -> Result<*>,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = successMessage
                onDone()
            }.onFailure { error ->
                _feedbackMessage.value = friendlyErrorMessage(error)
            }
        }
    }

    fun updateProfile(displayName: String, phone: String, company: String, onDone: () -> Unit = {}) =
        runAction("Profile updated.", onDone) {
            repository.updateUserProfile(displayName, phone, company)
        }

    fun placeOrder(
        product: Product,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        amountOverrideInr: Long? = null,
        onOrderCreated: (String) -> Unit = {},
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createOrder(
                product = product,
                customerName = currentDisplayName(),
                customerEmail = currentEmail(),
                paymentMethod = paymentMethod,
                transactionRef = transactionRef,
                amountOverrideInr = amountOverrideInr,
            )
            _isBusy.value = false
            result.onSuccess { orderId ->
                _feedbackMessage.value = if (transactionRef.trim().length >= 6) {
                    "Order placed. Payment reference submitted for admin verification."
                } else {
                    "Order created. Complete payment and submit your UTR reference to verify."
                }
                onOrderCreated(orderId)
            }.onFailure { error ->
                _feedbackMessage.value = friendlyErrorMessage(error)
            }
        }
    }

    fun submitPaymentReference(orderId: String, method: PaymentMethod, utr: String, onDone: () -> Unit = {}) =
        runAction("Payment reference sent for admin verification.", onDone) {
            repository.submitOrderPaymentRef(orderId, method, utr)
        }

    fun submitCustomRequest(
        phone: String,
        category: CustomCategory,
        projectTitle: String,
        requirements: String,
        budgetInr: Long,
        timelineDays: Long,
        onDone: () -> Unit = {},
    ) = runAction("Custom project request submitted. You'll receive a quote here.", onDone) {
        repository.submitCustomRequest(
            customerName = currentDisplayName(),
            customerEmail = currentEmail(),
            customerPhone = phone,
            category = category,
            projectTitle = projectTitle,
            requirements = requirements,
            budgetInr = budgetInr,
            timelineDays = timelineDays,
        )
    }

    fun respondToQuote(requestId: String, accept: Boolean) =
        runAction(if (accept) "Quotation accepted." else "Quotation declined.") {
            repository.customerRespondToQuote(requestId, accept)
        }

    fun submitSupportTicket(
        orderId: String,
        ticketType: TicketType,
        subject: String,
        message: String,
        onDone: () -> Unit = {},
    ) = runAction("Request submitted. Track updates under Support.", onDone) {
        repository.createSupportTicket(
            customerName = currentDisplayName(),
            customerEmail = currentEmail(),
            orderId = orderId,
            ticketType = ticketType,
            subject = subject,
            message = message,
        )
    }

    fun closeTicket(ticketId: String) = runAction("Ticket closed.") {
        repository.closeSupportTicket(ticketId)
    }

    // --- ADMIN ACTIONS ---
    fun saveProductWithVault(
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
        onDone: () -> Unit = {},
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val prodResult = repository.saveProduct(
                existingId = existingId,
                title = title,
                category = category,
                subcategory = subcategory,
                description = description,
                features = features,
                priceInr = priceInr,
                pricingType = pricingType,
                status = status,
                imageUrl = imageUrl,
                screenshotUrls = screenshotUrls,
                demoVideoUrl = demoVideoUrl,
                liveDemoUrl = liveDemoUrl,
                version = version,
                platformTech = platformTech,
            )
            prodResult.onSuccess { prodId ->
                if (vaultDownloadUrl.isNotBlank() || vaultFileName.isNotBlank() || vaultInstructions.isNotBlank()) {
                    val vaultResult = repository.saveDeliverable(
                        productId = prodId,
                        downloadUrl = vaultDownloadUrl,
                        fileName = vaultFileName,
                        fileSizeLabel = vaultFileSize,
                        deliveryInstructions = vaultInstructions,
                    )
                    vaultResult.onFailure { err ->
                        _isBusy.value = false
                        _feedbackMessage.value = "Product saved, but vault failed: ${friendlyErrorMessage(err)}"
                        onDone()
                        return@launch
                    }
                }
                _isBusy.value = false
                _feedbackMessage.value = if (existingId.isNullOrBlank()) "Product published." else "Product updated."
                onDone()
            }.onFailure { err ->
                _isBusy.value = false
                _feedbackMessage.value = friendlyErrorMessage(err)
            }
        }
    }

    fun deleteProduct(productId: String, onDone: () -> Unit = {}) =
        runAction("Product removed.", onDone) {
            repository.deleteProduct(productId)
        }

    fun adminUpdateOrder(
        orderId: String,
        paymentStatus: PaymentStatus,
        orderStatus: OrderStatus,
        amountInr: Long,
        deliveryUrl: String,
        deliveryFileName: String,
        deliveryNotes: String,
        onDone: () -> Unit = {},
    ) = runAction("Order updated and synced to customer.", onDone) {
        repository.adminUpdateOrder(
            orderId = orderId,
            paymentStatus = paymentStatus,
            orderStatus = orderStatus,
            amountInr = amountInr,
            deliveryUrl = deliveryUrl,
            deliveryFileName = deliveryFileName,
            deliveryNotes = deliveryNotes,
        )
    }

    fun adminUpdateCustomRequest(
        requestId: String,
        status: CustomRequestStatus,
        quotedPriceInr: Long,
        adminNotes: String,
        onDone: () -> Unit = {},
    ) = runAction("Quotation updated.", onDone) {
        repository.adminUpdateCustomRequest(requestId, status, quotedPriceInr, adminNotes)
    }

    fun adminReplyTicket(
        ticketId: String,
        status: TicketStatus,
        adminReply: String,
        onDone: () -> Unit = {},
    ) = runAction("Reply sent to customer.", onDone) {
        repository.adminReplyTicket(ticketId, status, adminReply)
    }

    fun saveStoreSettings(settings: StoreSettings, onDone: () -> Unit = {}) =
        runAction("Store & UPI settings saved.", onDone) {
            repository.saveStoreSettings(settings)
        }

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
