package org.oneticket.payments.service

import org.oneticket.payments.domain.OutboxEvent

interface EventPublisher {
    fun publish(event: OutboxEvent)
}