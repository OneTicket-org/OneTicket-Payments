package org.oneticket.payments.service

import org.oneticket.payments.domain.OutboxEvent
import java.util.UUID
import java.time.Instant

interface OutboxRepository {
    fun add(event: OutboxEvent)

    /** Oldest unpublished messages, locked so that concurrent relays skip them. Call inside a transaction. */
    fun lockUnpublished(limit: Int): List<OutboxEvent>

    /** Marks a message as published. Call inside the same transaction as lockUnpublished. */
    fun markPublished(id: UUID, at: Instant)
}
