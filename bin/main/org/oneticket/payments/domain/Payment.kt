package org.oneticket.payments.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID

enum class PaymentStatus {
    PENDING,
    SUCCEEDED,
    DECLINED,
    TIMED_OUT,
    REFUNDED
}

/** Exact amount of money with its ISO 4217 currency ([BIZ-22]): never a floating point. */
data class Money(
    val amount: BigDecimal,
    val currency: Currency
)

data class Payment(
    val id: String,
    val orderId: Long,
    val customerId: UUID,
    val amount: Money,
    val status: PaymentStatus,
    /** Row version, exposed as the strong ETag ([API-29]). */
    val version: Long,
    val createdAt: Instant,
    val completedAt: Instant?
) {
    /** A payment leaves PENDING exactly once: any other transition is illegal. */
    fun complete(outcome: PaymentStatus, at: Instant): Payment {
        require(outcome in setOf(PaymentStatus.SUCCEEDED, PaymentStatus.DECLINED, PaymentStatus.TIMED_OUT)) {
            "Not a final outcome: $outcome"
        }
        check(status == PaymentStatus.PENDING) { "Payment $id is $status, not PENDING" }
        return copy(status = outcome, completedAt = at)
    }
}

/** Port producing payment identifiers, so that services never generate ids themselves ([SVC-15]). */
fun interface PaymentIdGenerator {
    fun next(): String
}
