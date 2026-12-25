package org.oneticket.payments

import org.junit.jupiter.api.Test
import org.oneticket.payments.domain.Money
import org.oneticket.payments.domain.OutboxEvent
import org.oneticket.payments.domain.PaymentStatus
import org.oneticket.payments.service.OutboxRepository
import org.oneticket.payments.service.PaymentService
import org.oneticket.payments.store.JpaOutboxRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Writes on the real outbox, unless told to fail: used to prove the transaction rolls back. */
class SwitchableOutbox(private val real: OutboxRepository) : OutboxRepository {
    @Volatile
    var failing = false

    override fun add(event: OutboxEvent) {
        if (failing) throw IllegalStateException("outbox down")
        real.add(event)
    }

    override fun lockUnpublished(limit: Int) = real.lockUnpublished(limit)
    override fun markPublished(id: UUID, at: Instant) = real.markPublished(id, at)
}

@TestConfiguration
class SwitchableOutboxConfig {
    @Bean
    @Primary
    fun switchableOutbox(real: JpaOutboxRepository) = SwitchableOutbox(real)

}

@Testcontainers
@SpringBootTest(properties = ["SPRING_DATASOURCE_PASSWORD=test", "outbox.relay.enabled=false"])
@Import(SwitchableOutboxConfig::class)
class PaymentOutboxTest {

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:18")
    }

    @Autowired
    lateinit var service: PaymentService

    @Autowired
    lateinit var outbox: SwitchableOutbox

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var tx: TransactionTemplate

    private val customer = UUID.fromString("b3f1c2d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
    private fun money() = Money(BigDecimal("19.99"), Currency.getInstance("EUR"))

    private fun statusOf(id: String): String =
        jdbc.queryForObject("SELECT status FROM payments WHERE payment_id = ?", String::class.java, id)!!

    private fun outboxRows(id: String): List<String> =
        jdbc.queryForList(
            "SELECT event_type FROM outbox_events WHERE payload->'payload'->>'paymentId' = ?",
            String::class.java, id
        ).filterNotNull()

    @Test
    fun `the status change and the outbox row are saved together`() {
        outbox.failing = false
        val payment = service.createPayment(9001, customer, money())

        service.completePayment(payment.id, PaymentStatus.SUCCEEDED, "corr-1")

        assertEquals("SUCCEEDED", statusOf(payment.id))
        assertEquals(listOf("payment.succeeded"), outboxRows(payment.id))
        val unpublished = jdbc.queryForObject(
            "SELECT count(*) FROM outbox_events WHERE published_at IS NULL AND payload->'payload'->>'paymentId' = ?",
            Long::class.javaObjectType, payment.id
        )
        assertEquals(1L, unpublished)
    }

    @Test
    fun `if the outbox write fails the status change is rolled back`() {
        val payment = service.createPayment(9002, customer, money())

        outbox.failing = true
        try {
            assertFailsWith<IllegalStateException> {
                service.completePayment(payment.id, PaymentStatus.SUCCEEDED, "corr-2")
            }
        } finally {
            outbox.failing = false
        }

        assertEquals("PENDING", statusOf(payment.id))
        assertEquals(emptyList(), outboxRows(payment.id))
    }

    @Test
    fun `unpublished messages are locked and then marked as published`() {
        val payment = service.createPayment(9003, customer, money())
        service.completePayment(payment.id, PaymentStatus.TIMED_OUT, "corr-3")

        tx.executeWithoutResult {
            val pending = outbox.lockUnpublished(100).filter { it.payload.contains(payment.id) }
            assertEquals(listOf("payment.failed"), pending.map { it.type })
            outbox.markPublished(pending.single().id, Instant.parse("2026-12-25T12:00:00Z"))
        }

        tx.executeWithoutResult {
            assertTrue(outbox.lockUnpublished(100).none { it.payload.contains(payment.id) })
        }
    }
}