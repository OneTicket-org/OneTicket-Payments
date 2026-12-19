package org.oneticket.payments.api

import org.oneticket.payments.domain.Payment

data class MoneyDto(
    val amount: String?,
    val currency: String?
)

data class CreatePaymentRequest(
    val orderId: Long?,
    val customerId: String?,
    val amount: MoneyDto?
)

data class PaymentResponse(
    val id: String,
    val orderId: Long,
    val amount: MoneyDto,
    val status: String,
    val createdAt: String,
    val completedAt: String?
) {
    companion object {
        fun fromPayment(payment: Payment): PaymentResponse {
            return PaymentResponse(
                id = payment.id,
                orderId = payment.orderId,
                amount = MoneyDto(
                    amount = payment.amount.amount.setScale(2).toPlainString(),
                    currency = payment.amount.currency.currencyCode
                ),
                status = payment.status.name,
                createdAt = payment.createdAt.toString(),
                completedAt = payment.completedAt?.toString()
            )
        }
    }
}

