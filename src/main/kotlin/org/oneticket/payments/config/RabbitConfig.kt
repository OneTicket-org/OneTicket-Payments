package org.oneticket.payments.config

import org.springframework.amqp.core.TopicExchange
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** The exchange of events.md: topic, durable, kept when the broker restarts. */
@Configuration
class RabbitConfig {
    @Bean
    fun paymentsExchange() = TopicExchange("payments", true, false)
}