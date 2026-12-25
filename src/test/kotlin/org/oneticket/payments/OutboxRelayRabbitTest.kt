package org.oneticket.payments

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.rabbit.core.RabbitAdmin
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.rabbitmq.RabbitMQContainer
import java.util.UUID

@Testcontainers
@SpringBootTest(properties = ["SPRING_DATASOURCE_PASSWORD=test", "outbox.relay.delay-ms=200"])
class OutboxRelayRabbitTest {

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:18")

        @Container
        @ServiceConnection
        @JvmStatic
        val rabbitmq = RabbitMQContainer("rabbitmq:4-management")
    }

    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var rabbit: RabbitTemplate
    @Autowired lateinit var admin: RabbitAdmin
    @Autowired lateinit var exchange: TopicExchange

    @Test
    fun `an outbox row is published to the payments exchange and marked as published`() {
        // Without a bound queue the broker drops the message: create one, like Orders will.
        val queue = Queue("test-payments-relay", true)
        admin.declareExchange(exchange)
        admin.declareQueue(queue)
        admin.declareBinding(BindingBuilder.bind(queue).to(exchange).with("payment.*"))

        val id = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO outbox_events (id, event_type, payload) VALUES (?, ?, ?::jsonb)",
            id, "payment.succeeded", """{"hello":"world"}"""
        )

        val message = rabbit.receive(queue.name, 10_000)

        assertNotNull(message, "the relay did not publish within 10 seconds")
        assertEquals(id.toString(), message!!.messageProperties.messageId)
        assertEquals("payment.succeeded", message.messageProperties.receivedRoutingKey)
        assertEquals("""{"hello":"world"}""", String(message.body, Charsets.UTF_8).replace(" ", ""))

        // The row is marked a moment after the broker confirms, so wait briefly.
        var publishedAt: Any? = null
        repeat(20) {
            publishedAt = jdbc.queryForObject(
                "SELECT published_at FROM outbox_events WHERE id = ?", Any::class.java, id
            )
            if (publishedAt == null) Thread.sleep(100)
        }
        assertNotNull(publishedAt, "published_at was not set")
    }
}