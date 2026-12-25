package org.oneticket.payments.store

import org.oneticket.payments.domain.OutboxEvent
import org.oneticket.payments.service.OutboxRepository
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

@Repository
class JpaOutboxRepository(private val rows: OutboxDataRepository) : OutboxRepository {
    override fun add(event: OutboxEvent) {
        rows.save(OutboxRow(event.id, event.type, event.payload, event.createdAt))
    }

    override fun lockUnpublished(limit: Int): List<OutboxEvent> =
        rows.lockUnpublished(limit).map { it.toDomain() }

    override fun markPublished(id: UUID, at: Instant) {
        rows.findById(id).orElseThrow { IllegalStateException("Outbox row $id not found") }.publishedAt = at
    }
}