package org.oneticket.payments

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.oneticket.payments.domain.Money
import org.oneticket.payments.domain.Payment
import org.oneticket.payments.domain.PaymentStatus
import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID

class PaymentTransitionTest {
    private val t0 = Instant.parse("2026-12-25T10:00:00Z")

    private fun pending() = Payment(
        "pay_TEST000001", 1L, UUID.randomUUID(),
        Money(BigDecimal("19.99"), Currency.getInstance("EUR")),
        PaymentStatus.PENDING, 0, t0, null
    )

    @Test
    fun `a pending payment can succeed`() {
        val done = pending().complete(PaymentStatus.SUCCEEDED, t0.plusSeconds(5))
        assertEquals(PaymentStatus.SUCCEEDED, done.status)
        assertEquals(t0.plusSeconds(5), done.completedAt)
    }

    @Test
    fun `a completed payment cannot change again`() {
        val done = pending().complete(PaymentStatus.SUCCEEDED, t0.plusSeconds(5))
        assertThrows(IllegalStateException::class.java) {
            done.complete(PaymentStatus.DECLINED, t0.plusSeconds(6))
        }
    }

    @Test
    fun `pending is not a final outcome`() {
        assertThrows(IllegalArgumentException::class.java) {
            pending().complete(PaymentStatus.PENDING, t0)
        }
    }
}