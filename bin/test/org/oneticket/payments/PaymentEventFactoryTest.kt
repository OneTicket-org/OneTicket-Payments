package org.oneticket.payments

import org.oneticket.payments.domain.Money
import org.oneticket.payments.domain.Payment
import org.oneticket.payments.domain.PaymentStatus
import org.oneticket.payments.service.PaymentEventFactory
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PaymentEventFactoryTest {
    private val json = JsonMapper.builder().build()
    private val factory = PaymentEventFactory(json)
    private val t0 = Instant.parse("2026-12-25T10:00:00Z")
    private val done = t0.plusSeconds(5)

    private fun pending() = Payment(
        "pay_TEST000001", 6003L, UUID.randomUUID(),
        Money(BigDecimal("19.99"), Currency.getInstance("EUR")),
        PaymentStatus.PENDING, 0, t0, null
    )

    private fun parse(payload: String) = json.readValue(payload, Map::class.java)

    @Test
    fun `a succeeded payment produces payment succeeded with the amount`() {
        val event = factory.paymentCompleted(pending().complete(PaymentStatus.SUCCEEDED, done), "corr-1")

        assertEquals("payment.succeeded", event.type)
        val message = parse(event.payload)
        assertEquals(event.id.toString(), message["eventId"])
        assertEquals("payment.succeeded", message["type"])
        assertEquals(1, message["version"])
        assertEquals("corr-1", message["correlationId"])
        assertEquals("2026-12-25T10:00:05Z", message["occurredAt"])
        val payload = message["payload"] as Map<*, *>
        assertEquals("pay_TEST000001", payload["paymentId"])
        assertEquals(6003, payload["orderId"])
        assertEquals(mapOf("amount" to "19.99", "currency" to "EUR"), payload["amount"])
        assertNull(payload["reason"])
    }

    @Test
    fun `a timed out payment produces payment failed with the reason and no amount`() {
        val event = factory.paymentCompleted(pending().complete(PaymentStatus.TIMED_OUT, done), "corr-2")

        assertEquals("payment.failed", event.type)
        val payload = parse(event.payload)["payload"] as Map<*, *>
        assertEquals("TIMED_OUT", payload["reason"])
        assertNull(payload["amount"])
    }

    @Test
    fun `a pending payment has no event`() {
        assertFailsWith<IllegalArgumentException> { factory.paymentCompleted(pending(), "corr-3") }
    }
}