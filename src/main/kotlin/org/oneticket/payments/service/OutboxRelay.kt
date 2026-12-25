package org.oneticket.payments.service

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.temporal.ChronoUnit

/** Publishes the outbox messages: at least once, in creation order ([BIZ-20]). */
@Component
@ConditionalOnProperty(name = ["outbox.relay.enabled"], havingValue = "true", matchIfMissing = true)
class OutboxRelay(
    private val outbox: OutboxRepository,
    private val publisher: EventPublisher,
    private val clock: Clock,
    transactionManager: PlatformTransactionManager
) {
    private val log = LoggerFactory.getLogger(OutboxRelay::class.java)
    private val tx = TransactionTemplate(transactionManager)

    @Scheduled(fixedDelayString = "\${outbox.relay.delay-ms:1000}")
    fun run() {
        try {
            val sent = relayOnce()
            if (sent > 0) log.info("Published {} outbox message(s)", sent)
        } catch (e: Exception) {
            log.warn("Outbox relay failed, it will retry: {}", e.message)
        }
    }

    fun relayOnce(): Int = tx.execute {
        val batch = outbox.lockUnpublished(BATCH_SIZE)
        batch.forEach {
            publisher.publish(it)
            outbox.markPublished(it.id, clock.instant().truncatedTo(ChronoUnit.MICROS))
        }
        batch.size
    } ?: 0

    private companion object {
        const val BATCH_SIZE = 50
    }
}