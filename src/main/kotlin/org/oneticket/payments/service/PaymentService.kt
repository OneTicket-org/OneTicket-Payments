package org.oneticket.payments.service

import org.oneticket.payments.domain.Money
import org.oneticket.payments.domain.Payment
import org.oneticket.payments.domain.PaymentIdGenerator
import org.oneticket.payments.domain.PaymentStatus
import org.oneticket.payments.errors.OrderAlreadyHasPaymentException
import org.oneticket.payments.errors.PaymentNotFoundException

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

import java.time.Clock
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class PaymentService(
    private val repository: PaymentRepository,
    private val outbox: OutboxRepository,
    private val events: PaymentEventFactory,
    private val clock: Clock,
    private val ids: PaymentIdGenerator
) {

    fun createPayment(orderId: Long, customerId: UUID, amount: Money): Payment {
        repository.findByOrderId(orderId)?.let {
            throw OrderAlreadyHasPaymentException(orderId, it.id)
        }
        val payment = Payment(
            id = ids.next(),
            orderId = orderId,
            customerId = customerId,
            amount = amount,
            status = PaymentStatus.PENDING,
            version = 0,
            // PostgreSQL stores microseconds: truncating here keeps POST and GET identical.
            createdAt = clock.instant().truncatedTo(ChronoUnit.MICROS),
            completedAt = null
        )
        try {
            repository.save(payment)
        } catch (e: DataIntegrityViolationException) {
            // The check above is check-then-act: the UNIQUE constraint on order_id decides the race.
            val existing = repository.findByOrderId(orderId) ?: throw e
            throw OrderAlreadyHasPaymentException(orderId, existing.id)
        }
        return payment
    }

    @Transactional(readOnly = true)
    fun getPayment(id: String): Payment =
        repository.findById(id) ?: throw PaymentNotFoundException(id)

    @Transactional
    fun completePayment(id: String, outcome: PaymentStatus, correlationId: String): Payment {
        val payment = repository.findById(id) ?: throw PaymentNotFoundException(id)
        val done = payment.complete(outcome, clock.instant().truncatedTo(ChronoUnit.MICROS))
        repository.update(done)
        outbox.add(events.paymentCompleted(done, correlationId))
        return done
    }
}