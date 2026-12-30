package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- ADMIN CHECK ---
    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- USER PROFILE ---
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Customer").take(80)
                val email = (user.email?.takeIf { it.isNotBlank() } ?: "customer@hub.local").take(120)
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to displayName,
                    "email" to email,
                    "phone" to "",
                    "company" to "",
                    "photoUrl" to (user.photoUrl?.toString().orEmpty().take(600)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.GET, path, userId) }
        )
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        company: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Name must be between 1 and 80 characters." }
            require(phone.trim().length <= 20) { "Phone must be 20 characters or less." }
            require(company.trim().length <= 100) { "Company must be 100 characters or less." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim(),
                    "company" to company.trim(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsers(expectedAdminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedAdminUid) }
        )
    }

    // --- PRODUCTS ---
    fun observeProducts(expectedUid: String): Flow<List<Product>> = flow {
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedUid) }
        )
    }

    suspend fun saveProduct(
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
    ): Result<String> {
        val path = if (existingId.isNullOrBlank()) "products" else "products/$existingId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSub = subcategory.trim().ifBlank { category.label }
            val cleanDesc = description.trim()
            val cleanImage = imageUrl.trim()
            val cleanVideo = demoVideoUrl.trim()
            val cleanLive = liveDemoUrl.trim()
            val cleanFeatures = features.map { it.trim() }.filter { it.isNotEmpty() }.take(20).map { it.take(160) }
            val cleanShots = screenshotUrls.map { it.trim() }.filter { it.startsWith("https://") }.take(10).map { it.take(600) }
            val cleanPrice = if (pricingType == PricingType.CUSTOM) 0L else priceInr.coerceIn(0L, 10_000_000L)

            require(cleanTitle.length in 2..120) { "Product title must be 2–120 characters." }
            require(cleanSub.length in 1..60) { "Subcategory must be 1–60 characters." }
            require(cleanDesc.length in 10..4000) { "Description must be 10–4000 characters." }
            require(isValidHttpsOrBlank(cleanImage)) { "Cover image URL must start with https://" }
            require(isValidHttpsOrBlank(cleanVideo)) { "Demo video URL must start with https://" }
            require(isValidHttpsOrBlank(cleanLive)) { "Live demo URL must start with https://" }

            val col = db.collection("products")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                val payload = mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "subcategory" to cleanSub,
                    "description" to cleanDesc,
                    "features" to cleanFeatures,
                    "priceInr" to cleanPrice,
                    "pricingType" to pricingType.name,
                    "status" to status.name,
                    "imageUrl" to cleanImage.take(600),
                    "screenshotUrls" to cleanShots,
                    "demoVideoUrl" to cleanVideo.take(600),
                    "liveDemoUrl" to cleanLive.take(600),
                    "version" to version.trim().take(40),
                    "platformTech" to platformTech.trim().take(120),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val payload = mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "subcategory" to cleanSub,
                    "description" to cleanDesc,
                    "features" to cleanFeatures,
                    "priceInr" to cleanPrice,
                    "pricingType" to pricingType.name,
                    "status" to status.name,
                    "imageUrl" to cleanImage.take(600),
                    "screenshotUrls" to cleanShots,
                    "demoVideoUrl" to cleanVideo.take(600),
                    "liveDemoUrl" to cleanLive.take(600),
                    "version" to version.trim().take(40),
                    "platformTech" to platformTech.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(existingId).update(payload).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank())
            db.collection("products").document(productId).delete().await()
            try {
                db.collection("productDeliverables").document(productId).delete().await()
            } catch (_: Exception) {
                // Vault doc may not exist
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PROTECTED DELIVERABLES VAULT (Admin Only) ---
    fun observeDeliverables(expectedAdminUid: String): Flow<List<ProductDeliverable>> = flow {
        val path = "productDeliverables"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(ProductDeliverable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedAdminUid) }
        )
    }

    suspend fun saveDeliverable(
        productId: String,
        downloadUrl: String,
        fileName: String,
        fileSizeLabel: String,
        deliveryInstructions: String,
    ): Result<Unit> {
        val path = "productDeliverables/$productId"
        return try {
            requireUserId()
            val cleanUrl = downloadUrl.trim()
            require(productId.isNotBlank())
            require(isValidHttpsOrBlank(cleanUrl)) { "Download URL must start with https://" }
            val docRef = db.collection("productDeliverables").document(productId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "downloadUrl" to cleanUrl.take(1000),
                        "fileName" to fileName.trim().take(200),
                        "fileSizeLabel" to fileSizeLabel.trim().take(40),
                        "deliveryInstructions" to deliveryInstructions.trim().take(2000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to productId,
                        "downloadUrl" to cleanUrl.take(1000),
                        "fileName" to fileName.trim().take(200),
                        "fileSizeLabel" to fileSizeLabel.trim().take(40),
                        "deliveryInstructions" to deliveryInstructions.trim().take(2000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---
    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeAllOrders(expectedAdminUid: String): Flow<List<Order>> = flow {
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedAdminUid) }
        )
    }

    suspend fun createOrder(
        product: Product,
        customerName: String,
        customerEmail: String,
        paymentMethod: PaymentMethod,
        transactionRef: String,
        amountOverrideInr: Long? = null,
    ): Result<String> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Invalid product." }
            require(product.statusEnum == ProductStatus.AVAILABLE) { "This product is not currently available." }
            val cleanRef = transactionRef.trim().take(100)
            val hasRef = cleanRef.length >= 6
            val finalAmount = if (product.pricingEnum == PricingType.CUSTOM && amountOverrideInr != null) {
                amountOverrideInr.coerceIn(0L, 10_000_000L)
            } else {
                product.priceInr.coerceIn(0L, 10_000_000L)
            }
            val receiptSuffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val receiptNumber = "ZDH-2026-$receiptSuffix"
            val docRef = db.collection(path).document()
            val payload = mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                "customerEmail" to customerEmail.trim().take(120),
                "productId" to product.id,
                "productTitle" to product.title.trim().take(120),
                "productCategory" to product.categoryEnum.name,
                "amountInr" to finalAmount,
                "paymentMethod" to paymentMethod.name,
                "transactionRef" to cleanRef,
                "paymentStatus" to if (hasRef) PaymentStatus.SUBMITTED.name else PaymentStatus.PENDING_VERIFICATION.name,
                "orderStatus" to if (hasRef) OrderStatus.UNDER_REVIEW.name else OrderStatus.AWAITING_PAYMENT.name,
                "deliveryUrl" to "",
                "deliveryFileName" to "",
                "deliveryNotes" to "",
                "receiptNumber" to receiptNumber,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitOrderPaymentRef(
        orderId: String,
        paymentMethod: PaymentMethod,
        transactionRef: String,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleanRef = transactionRef.trim()
            require(cleanRef.length in 6..100) { "Enter a valid UTR / payment reference (at least 6 characters)." }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "paymentMethod" to paymentMethod.name,
                    "transactionRef" to cleanRef,
                    "paymentStatus" to PaymentStatus.SUBMITTED.name,
                    "orderStatus" to OrderStatus.UNDER_REVIEW.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrder(
        orderId: String,
        paymentStatus: PaymentStatus,
        orderStatus: OrderStatus,
        amountInr: Long,
        deliveryUrl: String,
        deliveryFileName: String,
        deliveryNotes: String,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleanUrl = deliveryUrl.trim()
            require(isValidHttpsOrBlank(cleanUrl)) { "Delivery URL must start with https://" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "paymentStatus" to paymentStatus.name,
                    "orderStatus" to orderStatus.name,
                    "amountInr" to amountInr.coerceIn(0L, 10_000_000L),
                    "deliveryUrl" to cleanUrl.take(1000),
                    "deliveryFileName" to deliveryFileName.trim().take(200),
                    "deliveryNotes" to deliveryNotes.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOM REQUESTS ---
    fun observeMyCustomRequests(userId: String): Flow<List<CustomRequest>> = flow {
        val path = "customRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeAllCustomRequests(expectedAdminUid: String): Flow<List<CustomRequest>> = flow {
        val path = "customRequests"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedAdminUid) }
        )
    }

    suspend fun submitCustomRequest(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        category: CustomCategory,
        projectTitle: String,
        requirements: String,
        budgetInr: Long,
        timelineDays: Long,
    ): Result<String> {
        val path = "customRequests"
        return try {
            val uid = requireUserId()
            val cleanTitle = projectTitle.trim()
            val cleanReq = requirements.trim()
            require(cleanTitle.length in 3..120) { "Project title must be 3–120 characters." }
            require(cleanReq.length in 10..4000) { "Please describe your requirements (at least 10 characters)." }
            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                    "customerEmail" to customerEmail.trim().take(120),
                    "customerPhone" to customerPhone.trim().take(20),
                    "category" to category.name,
                    "projectTitle" to cleanTitle,
                    "requirements" to cleanReq,
                    "budgetInr" to budgetInr.coerceIn(0L, 100_000_000L),
                    "timelineDays" to timelineDays.coerceIn(0L, 365L),
                    "status" to CustomRequestStatus.OPEN.name,
                    "quotedPriceInr" to 0L,
                    "adminNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun customerRespondToQuote(requestId: String, accept: Boolean): Result<Unit> {
        val path = "customRequests/$requestId"
        return try {
            requireUserId()
            db.collection("customRequests").document(requestId).update(
                mapOf(
                    "status" to if (accept) CustomRequestStatus.ACCEPTED.name else CustomRequestStatus.DECLINED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCustomRequest(
        requestId: String,
        status: CustomRequestStatus,
        quotedPriceInr: Long,
        adminNotes: String,
    ): Result<Unit> {
        val path = "customRequests/$requestId"
        return try {
            requireUserId()
            db.collection("customRequests").document(requestId).update(
                mapOf(
                    "status" to status.name,
                    "quotedPriceInr" to quotedPriceInr.coerceIn(0L, 100_000_000L),
                    "adminNotes" to adminNotes.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SUPPORT & REFUND TICKETS ---
    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "supportTickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeAllTickets(expectedAdminUid: String): Flow<List<SupportTicket>> = flow {
        val path = "supportTickets"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, expectedAdminUid) }
        )
    }

    suspend fun createSupportTicket(
        customerName: String,
        customerEmail: String,
        orderId: String,
        ticketType: TicketType,
        subject: String,
        message: String,
    ): Result<String> {
        val path = "supportTickets"
        return try {
            val uid = requireUserId()
            val cleanSubj = subject.trim()
            val cleanMsg = message.trim()
            require(cleanSubj.length in 3..120) { "Subject must be 3–120 characters." }
            require(cleanMsg.length in 5..3000) { "Message must be at least 5 characters." }
            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                    "customerEmail" to customerEmail.trim().take(120),
                    "orderId" to orderId.trim().take(128),
                    "ticketType" to ticketType.name,
                    "subject" to cleanSubj,
                    "message" to cleanMsg,
                    "status" to TicketStatus.OPEN.name,
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeSupportTicket(ticketId: String): Result<Unit> {
        val path = "supportTickets/$ticketId"
        return try {
            requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to TicketStatus.CLOSED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReplyTicket(
        ticketId: String,
        status: TicketStatus,
        adminReply: String,
    ): Result<Unit> {
        val path = "supportTickets/$ticketId"
        return try {
            requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to adminReply.trim().take(3000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STORE SETTINGS ---
    fun observeStoreSettings(expectedUid: String): Flow<StoreSettings> = flow {
        val path = "storeSettings/main"
        emitAll(
            db.collection("storeSettings").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(StoreSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: StoreSettings()
                }
                .catch { handleStreamError(it, OperationType.GET, path, expectedUid) }
        )
    }

    suspend fun saveStoreSettings(settings: StoreSettings): Result<Unit> {
        val path = "storeSettings/main"
        return try {
            requireUserId()
            val cleanWebsite = settings.websiteUrl.trim()
            require(isValidHttpsOrBlank(cleanWebsite)) { "Website URL must start with https://" }
            val docRef = db.collection("storeSettings").document("main")
            val payload = mapOf(
                "businessName" to settings.businessName.trim().ifBlank { "Zeeshan Digital Hub" }.take(100),
                "upiId" to settings.upiId.trim().take(100),
                "upiPayeeName" to settings.upiPayeeName.trim().ifBlank { "Zeeshan Digital Hub" }.take(100),
                "supportEmail" to settings.supportEmail.trim().take(120),
                "supportPhone" to settings.supportPhone.trim().take(30),
                "whatsappNumber" to settings.whatsappNumber.trim().take(30),
                "websiteUrl" to cleanWebsite.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
