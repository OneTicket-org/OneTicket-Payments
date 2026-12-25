package org.oneticket.payments.service

import com.fasterxml.jackson.annotation.JsonInclude
import org.oneticket.payments.domain.OutboxEvent
import org.oneticket.payments.domain.Payment
import org.oneticket.payments.domain.PaymentStatus
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper
import java.util.UUID

data class MoneyMessage(val amount: String, val currency: String)

@JsonInclude(JsonInclude.Include.NON_NULL)
data class PaymentEventPayload(
    val paymentId: String,
    val orderId: Long,
    val amount: MoneyMessage? = null,
    val reason: String? = null
)

data class PaymentEventEnvelope(
    val eventId: String,
    val type: String,
    val version: Int,
    val occurredAt: String,
    val correlationId: String,
    val payload: PaymentEventPayload
)

/** Builds the messages of events.md for a payment that has just completed. */
@Component
class PaymentEventFactory(private val json: ObjectMapper) {

    fun paymentCompleted(payment: Payment, correlationId: String): OutboxEvent {
        val occurredAt = requireNotNull(payment.completedAt) { "Payment ${payment.id} is not completed" }
        val (type, payload) = when (payment.status) {
            PaymentStatus.SUCCEEDED -> "payment.succeeded" to PaymentEventPayload(
                paymentId = payment.id,
                orderId = payment.orderId,
                amount = MoneyMessage(
                    payment.amount.amount.setScale(2).toPlainString(),
                    payment.amount.currency.currencyCode
                )
            )
            PaymentStatus.DECLINED, PaymentStatus.TIMED_OUT -> "payment.failed" to PaymentEventPayload(
                paymentId = payment.id,
                orderId = payment.orderId,
                reason = payment.status.name
            )
            else -> throw IllegalArgumentException("No event for status ${payment.status}")
        }
        val id = UUID.randomUUID()
        val envelope = PaymentEventEnvelope(id.toString(), type, 1, occurredAt.toString(), correlationId, payload)
        return OutboxEvent(id, type, json.writeValueAsString(envelope), occurredAt)
    }
}