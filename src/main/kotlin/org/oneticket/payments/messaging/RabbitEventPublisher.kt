package org.oneticket.payments.messaging

import org.oneticket.payments.domain.OutboxEvent
import org.oneticket.payments.service.EventPublisher
import org.springframework.amqp.core.MessageBuilder
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Component

@Component
class RabbitEventPublisher(private val rabbit: RabbitTemplate) : EventPublisher {

    override fun publish(event: OutboxEvent) {
        val message = MessageBuilder.withBody(event.payload.toByteArray(Charsets.UTF_8))
            .setContentType(MessageProperties.CONTENT_TYPE_JSON)
            .setMessageId(event.id.toString())
            .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
            .build()
        rabbit.invoke { ops ->
            ops.send(EXCHANGE, event.type, message)
            // Wait until the broker has taken responsibility for the message.
            ops.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MS)
            true
        }
    }

    companion object {
        const val EXCHANGE = "payments"
        private const val CONFIRM_TIMEOUT_MS = 5000L
    }
}