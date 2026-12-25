package org.oneticket.payments.store

import org.oneticket.payments.domain.Payment
import org.oneticket.payments.errors.PaymentNotFoundException
import org.oneticket.payments.service.PaymentRepository

import org.springframework.stereotype.Repository

@Repository
class JpaPaymentRepository(private val payments: PaymentDataRepository) : PaymentRepository {

    // Flush before returning so a duplicate order is reported to the caller ([BIZ-17]).
    override fun save(payment: Payment) {
        payments.saveAndFlush(PaymentRow.fromDomain(payment))
    }

    override fun findById(id: String): Payment? =
        payments.findById(id).orElse(null)?.toDomain()

    override fun findByOrderId(orderId: Long): Payment? =
        payments.findByOrderId(orderId)?.toDomain()

    override fun update(payment: Payment) {
        val row = payments.findById(payment.id).orElseThrow { PaymentNotFoundException(payment.id) }
        row.status = payment.status
        row.completedAt = payment.completedAt
        payments.saveAndFlush(row)
    }
}
