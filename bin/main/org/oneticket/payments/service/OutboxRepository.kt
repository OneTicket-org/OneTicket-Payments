package org.oneticket.payments.service

import org.oneticket.payments.domain.OutboxEvent

interface OutboxRepository {
    fun add(event: OutboxEvent)
}