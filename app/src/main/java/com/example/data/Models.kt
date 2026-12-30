package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

const val PRIMARY_ADMIN_EMAIL = "zeeshanmaniyar9270@gmail.com"

enum class ProductCategory(val label: String, val startingLabel: String, val shortLabel: String) {
    MOBILE_APP("Mobile Applications", "Starting ₹3,000", "Apps"),
    WEBSITE("Websites", "Starting ₹4,000", "Websites"),
    GAME("Games", "Custom Pricing", "Games");

    companion object {
        fun fromRaw(raw: String): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: MOBILE_APP
    }
}

enum class PricingType(val label: String) {
    FIXED("Fixed Price"),
    STARTING_AT("Starting At"),
    CUSTOM("Custom Quote");

    companion object {
        fun fromRaw(raw: String): PricingType =
            entries.firstOrNull { it.name == raw } ?: STARTING_AT
    }
}

enum class ProductStatus(val label: String) {
    AVAILABLE("Available"),
    SOLD("Sold"),
    DRAFT("Draft");

    companion object {
        fun fromRaw(raw: String): ProductStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI App"),
    CARD_LINK("Card / Gateway Link"),
    BANK_TRANSFER("IMPS / NEFT");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class PaymentStatus(val label: String) {
    PENDING_VERIFICATION("Awaiting Payment"),
    SUBMITTED("Reference Submitted"),
    VERIFIED("Verified"),
    REJECTED("Rejected"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class OrderStatus(val label: String) {
    AWAITING_PAYMENT("Awaiting Payment"),
    UNDER_REVIEW("Under Review"),
    CONFIRMED("Confirmed"),
    DELIVERED("Delivered"),
    REFUNDED("Refunded"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: AWAITING_PAYMENT
    }
}

enum class CustomCategory(val label: String) {
    MOBILE_APP("Mobile App"),
    WEBSITE("Website"),
    GAME("Game"),
    MODIFICATION("Feature Modification");

    companion object {
        fun fromRaw(raw: String): CustomCategory =
            entries.firstOrNull { it.name == raw } ?: MOBILE_APP
    }
}

enum class CustomRequestStatus(val label: String) {
    OPEN("Open"),
    QUOTED("Quoted"),
    ACCEPTED("Accepted"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    DECLINED("Declined");

    companion object {
        fun fromRaw(raw: String): CustomRequestStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class TicketType(val label: String) {
    SUPPORT("General Support"),
    REFUND("Refund Request"),
    DELIVERY_ISSUE("Delivery Issue"),
    BILLING("Payment / Billing");

    companion object {
        fun fromRaw(raw: String): TicketType =
            entries.firstOrNull { it.name == raw } ?: SUPPORT
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val company: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ProductCategory.MOBILE_APP.name,
    val subcategory: String = "",
    val description: String = "",
    val features: List<String> = emptyList(),
    val priceInr: Long = 0L,
    val pricingType: String = PricingType.STARTING_AT.name,
    val status: String = ProductStatus.AVAILABLE.name,
    val imageUrl: String = "",
    val screenshotUrls: List<String> = emptyList(),
    val demoVideoUrl: String = "",
    val liveDemoUrl: String = "",
    val version: String = "",
    val platformTech: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ProductCategory get() = ProductCategory.fromRaw(category)
    val pricingEnum: PricingType get() = PricingType.fromRaw(pricingType)
    val statusEnum: ProductStatus get() = ProductStatus.fromRaw(status)

    fun formattedPrice(): String = when (pricingEnum) {
        PricingType.CUSTOM -> "Custom Pricing"
        PricingType.STARTING_AT -> if (priceInr > 0L) "From ${formatInr(priceInr)}" else "Custom Pricing"
        PricingType.FIXED -> if (priceInr > 0L) formatInr(priceInr) else "Custom Pricing"
    }
}

@Keep
@IgnoreExtraProperties
data class ProductDeliverable(
    @DocumentId val id: String = "",
    val productId: String = "",
    val downloadUrl: String = "",
    val fileName: String = "",
    val fileSizeLabel: String = "",
    val deliveryInstructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val productCategory: String = ProductCategory.MOBILE_APP.name,
    val amountInr: Long = 0L,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val transactionRef: String = "",
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.name,
    val orderStatus: String = OrderStatus.AWAITING_PAYMENT.name,
    val deliveryUrl: String = "",
    val deliveryFileName: String = "",
    val deliveryNotes: String = "",
    val receiptNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ProductCategory get() = ProductCategory.fromRaw(productCategory)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val orderStatusEnum: OrderStatus get() = OrderStatus.fromRaw(orderStatus)
}

@Keep
@IgnoreExtraProperties
data class CustomRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val category: String = CustomCategory.MOBILE_APP.name,
    val projectTitle: String = "",
    val requirements: String = "",
    val budgetInr: Long = 0L,
    val timelineDays: Long = 0L,
    val status: String = CustomRequestStatus.OPEN.name,
    val quotedPriceInr: Long = 0L,
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: CustomCategory get() = CustomCategory.fromRaw(category)
    val statusEnum: CustomRequestStatus get() = CustomRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val orderId: String = "",
    val ticketType: String = TicketType.SUPPORT.name,
    val subject: String = "",
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val ticketTypeEnum: TicketType get() = TicketType.fromRaw(ticketType)
    val statusEnum: TicketStatus get() = TicketStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "",
    val businessName: String = "Zeeshan Digital Hub",
    val upiId: String = "",
    val upiPayeeName: String = "Zeeshan Digital Hub",
    val supportEmail: String = PRIMARY_ADMIN_EMAIL,
    val supportPhone: String = "",
    val whatsappNumber: String = "",
    val websiteUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 0
    return formatter.format(amount)
}

fun isValidHttpsOrBlank(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.isEmpty() || trimmed.startsWith("https://")
}
