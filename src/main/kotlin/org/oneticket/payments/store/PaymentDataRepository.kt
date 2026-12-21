package org.oneticket.payments.store

import org.springframework.data.jpa.repository.JpaRepository

interface PaymentDataRepository : JpaRepository<PaymentRow, String> {
    fun findByOrderId(orderId: Long): PaymentRow?
}
