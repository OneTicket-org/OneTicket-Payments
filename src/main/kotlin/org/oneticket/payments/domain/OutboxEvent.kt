package org.oneticket.payments.domain

import java.time.Instant
import java.util.UUID

/** A message to publish, stored in the same transaction as the change that caused it ([BIZ-20]). */
data class OutboxEvent(
    val id: UUID,
    /** Routing key, for example payment.succeeded. */
    val type: String,
    /** The whole message as JSON, envelope included. */
    val payload: String,
    val createdAt: Instant
)