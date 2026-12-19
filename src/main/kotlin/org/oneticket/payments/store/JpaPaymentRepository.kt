package org.oneticket.payments.store

import org.oneticket.payments.domain.Payment
import org.oneticket.payments.service.PaymentRepository

import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class JpaPaymentRepository(private val em: EntityManager) : PaymentRepository {

    // Flush inside this transaction so a duplicate order is reported before returning ([BIZ-17]).
    @Transactional
    override fun save(payment: Payment) {
        em.persist(PaymentEntity.fromDomain(payment))
        em.flush()
    }

    @Transactional(readOnly = true)
    override fun findById(id: String): Payment? =
        em.find(PaymentEntity::class.java, id)?.toDomain()

    @Transactional(readOnly = true)
    override fun findByOrderId(orderId: Long): Payment? =
        em.createQuery("select p from PaymentEntity p where p.orderId = :orderId", PaymentEntity::class.java)
            .setParameter("orderId", orderId)
            .resultList.firstOrNull()?.toDomain()
}
