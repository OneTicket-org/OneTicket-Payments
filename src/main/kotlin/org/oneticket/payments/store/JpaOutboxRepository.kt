package org.oneticket.payments.store

import org.oneticket.payments.domain.OutboxEvent
import org.oneticket.payments.service.OutboxRepository
import org.springframework.stereotype.Repository

@Repository
class JpaOutboxRepository(private val rows: OutboxDataRepository) : OutboxRepository {
    override fun add(event: OutboxEvent) {
        rows.save(OutboxRow(event.id, event.type, event.payload, event.createdAt))
    }
}