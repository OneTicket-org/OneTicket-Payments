package org.oneticket.payments.store

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import jakarta.persistence.Version
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.oneticket.payments.domain.Money
import org.oneticket.payments.domain.Payment
import org.oneticket.payments.domain.PaymentStatus
import org.springframework.data.domain.Persistable
import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID

/** Persistence representation of a payment ([SVC-06], [STY-35]). */
@Entity
@Table(name = "payments")
class PaymentRow(
    @Id @Column(name = "payment_id", length = 255) var paymentId: String,
    @Column(name = "order_id", nullable = false, unique = true) var orderId: Long,
    @Column(name = "customer_id", nullable = false) var customerId: UUID,
    @Column(nullable = false, precision = 12, scale = 2) var amount: BigDecimal,
    @JdbcTypeCode(SqlTypes.CHAR) @Column(nullable = false, length = 3) var currency: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) var status: PaymentStatus,
    @Version @Column(nullable = false) var version: Long,
    @Column(name = "created_at", nullable = false) var createdAt: Instant,
    @Column(name = "completed_at") var completedAt: Instant?
) : Persistable<String> {
    // Payment identifiers are assigned before insertion. Tell Spring Data to persist new rows.
    @Transient
    private var newRow: Boolean = true

    override fun getId(): String = paymentId
    override fun isNew(): Boolean = newRow

    @PostLoad
    @PostPersist
    private fun markExisting() {
        newRow = false
    }

    override fun equals(other: Any?): Boolean = this === other || (other is PaymentRow && paymentId == other.paymentId)
    override fun hashCode(): Int = paymentId.hashCode()

    fun toDomain(): Payment = Payment(
        paymentId, orderId, customerId, Money(amount, Currency.getInstance(currency.trim())),
        status, version, createdAt, completedAt
    )

    companion object {
        fun fromDomain(payment: Payment): PaymentRow = PaymentRow(
            payment.id, payment.orderId, payment.customerId, payment.amount.amount,
            payment.amount.currency.currencyCode, payment.status, payment.version,
            payment.createdAt, payment.completedAt
        )
    }
}
