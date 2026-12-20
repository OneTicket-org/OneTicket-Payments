package org.oneticket.payments.dto

import com.fasterxml.jackson.annotation.JsonProperty
import org.oneticket.payments.domain.Payment

data class MoneyDto(
    val amount: String?,
    val currency: String?
)

data class CreatePaymentRequest(
    val orderId: Long?,
    val customerId: String?,
    @get:JsonProperty("amount") @param:JsonProperty("amount") val money: MoneyDto?
)

data class PaymentResponse(
    val id: String,
    val orderId: Long,
    @get:JsonProperty("amount") @param:JsonProperty("amount") val money: MoneyDto,
    val status: String,
    val createdAt: String,
    val completedAt: String?
) {
    companion object {
        fun fromPayment(payment: Payment): PaymentResponse {
            return PaymentResponse(
                id = payment.id,
                orderId = payment.orderId,
                money = MoneyDto(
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

