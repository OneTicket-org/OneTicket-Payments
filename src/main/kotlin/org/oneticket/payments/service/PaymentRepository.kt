package org.oneticket.payments.service

import org.oneticket.payments.domain.Payment

interface PaymentRepository {
    /** A duplicate order is reported as a data integrity violation. */
    fun save(payment: Payment)
    fun findById(id: String): Payment?
    fun findByOrderId(orderId: Long): Payment?
}
